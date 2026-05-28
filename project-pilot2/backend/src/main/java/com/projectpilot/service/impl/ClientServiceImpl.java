package com.projectpilot.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.ResultCode;
import com.projectpilot.dto.ClientDTO;
import com.projectpilot.entity.Client;
import com.projectpilot.entity.ClientCommunication;
import com.projectpilot.entity.Person;
import com.projectpilot.entity.Project;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.ClientCommunicationMapper;
import com.projectpilot.mapper.ClientMapper;
import com.projectpilot.mapper.PersonMapper;
import com.projectpilot.mapper.ProjectMapper;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.ClientService;
import com.projectpilot.service.SmartTableDataSyncService;
import com.projectpilot.service.ai.QwenService;
import com.projectpilot.vo.ClientActivityVO;
import com.projectpilot.vo.ClientDetailVO;
import com.projectpilot.vo.ClientInsightVO;
import com.projectpilot.vo.ClientVO;
import com.projectpilot.vo.ProjectSimpleVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 客户服务实现类
 * 借鉴 Krayin CRM 的 PersonRepository 实现
 */
@Slf4j
@Service
public class ClientServiceImpl implements ClientService {
    
    @Autowired
    private ClientMapper clientMapper;

    @Autowired
    private ProjectMapper projectMapper;

    @Autowired
    private QwenService qwenService;

    @Autowired
    private ClientCommunicationMapper clientCommunicationMapper;

    @Autowired
    private PersonMapper personMapper;

    @Autowired
    private AdminAccessService adminAccessService;

    @Autowired
    private SmartTableDataSyncService dataSyncService;
    
    @Override
    public Page<Client> getClientList(int page, int size, String keyword, Long userId) {
        Page<Client> pageObj = new Page<>(page, size);
        
        LambdaQueryWrapper<Client> wrapper = new LambdaQueryWrapper<>();
        applyAccessibleClientFilter(wrapper, userId);
        if (StringUtils.isNotBlank(keyword)) {
            wrapper.and(w -> w
                .like(Client::getName, keyword)
                .or()
                .like(Client::getOrganization, keyword)
                .or()
                .like(Client::getIndustry, keyword)
            );
        }
        wrapper.orderByDesc(Client::getCreatedAt);
        
        return clientMapper.selectPage(pageObj, wrapper);
    }
    
    @Override
    public Client getClientById(Long id, Long userId) {
        return resolveAccessibleClientContext(id, userId).client();
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Client createClient(ClientDTO dto, Long currentUserId) {
        if (currentUserId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        Client client = new Client();
        BeanUtils.copyProperties(dto, client);
        
        // 处理 JSON 字段
        if (dto.getEmails() != null && !dto.getEmails().isEmpty()) {
            client.setEmails(JSON.toJSONString(dto.getEmails()));
        }
        if (dto.getContactNumbers() != null && !dto.getContactNumbers().isEmpty()) {
            client.setContactNumbers(JSON.toJSONString(dto.getContactNumbers()));
        }
        if (dto.getTags() != null && !dto.getTags().isEmpty()) {
            client.setTags(JSON.toJSONString(dto.getTags()));
        }
        
        // 设置默认值
        if (client.getHealthScore() == null) {
            client.setHealthScore(80);
        }
        if (StringUtils.isBlank(client.getStrategicLevel())) {
            client.setStrategicLevel("B");
        }
        client.setCreatorId(currentUserId);
        client.setUserId(resolveOwnerId(dto, currentUserId));
        
        clientMapper.insert(client);
        dataSyncService.syncClient(client);
        
        log.info("创建客户成功: id={}, name={}", client.getId(), client.getName());
        return client;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Client updateClient(Long id, ClientDTO dto, Long currentUserId) {
        Client client = requireAccessibleClient(id, currentUserId);
        Long originalOwnerId = client.getUserId();
        Long originalCreatorId = client.getCreatorId();
        
        BeanUtils.copyProperties(dto, client);
        client.setId(id);
        client.setCreatorId(originalCreatorId != null ? originalCreatorId : currentUserId);
        if (!adminAccessService.hasGlobalAccess(currentUserId)) {
            client.setUserId(originalOwnerId != null ? originalOwnerId : currentUserId);
        } else {
            client.setUserId(dto.getUserId() != null ? dto.getUserId() : originalOwnerId);
        }
        
        // 处理 JSON 字段
        if (dto.getEmails() != null) {
            client.setEmails(JSON.toJSONString(dto.getEmails()));
        }
        if (dto.getContactNumbers() != null) {
            client.setContactNumbers(JSON.toJSONString(dto.getContactNumbers()));
        }
        if (dto.getTags() != null) {
            client.setTags(JSON.toJSONString(dto.getTags()));
        }
        
        clientMapper.updateById(client);
        dataSyncService.syncClient(client);
        
        log.info("更新客户成功: id={}, name={}", client.getId(), client.getName());
        return client;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteClient(Long id, Long currentUserId) {
        requireAccessibleClient(id, currentUserId);
        int result = clientMapper.deleteById(id);
        if (result > 0) {
            dataSyncService.removeSourceRecord("clients", id);
        }
        
        log.info("删除客户: id={}, result={}", id, result);
        return result > 0;
    }
    
    @Override
    public ClientDetailVO getClientDetail(Long id, Long userId) {
        ClientAccessContext accessContext = resolveAccessibleClientContext(id, userId);
        if (accessContext.legacyPerson()) {
            return buildLegacyClientDetail(accessContext.client());
        }
        // 一次查询获取客户及关联项目（解决N+1问题）
        List<Map<String, Object>> clientWithProjects = clientMapper.selectClientWithProjects(id);
        if (clientWithProjects.isEmpty()) {
            throw new RuntimeException("客户不存在");
        }

        ClientDetailVO detailVO = new ClientDetailVO();

        // 构建客户信息（从第一行数据）
        Map<String, Object> firstRow = clientWithProjects.get(0);
        Client client = buildClientFromRow(firstRow);
        ClientVO clientVO = convertToVO(client);
        detailVO.setClient(clientVO);

        // 构建项目列表（从所有行数据）
        List<ProjectSimpleVO> projectVOs = new ArrayList<>();
        List<Project> projects = new ArrayList<>();

        for (Map<String, Object> row : clientWithProjects) {
            Long projectId = toLong(row.get("project_id"));
            if (projectId != null) {
                ProjectSimpleVO vo = new ProjectSimpleVO();
                vo.setId(projectId);
                vo.setName(toStringValue(row.get("project_name")));
                vo.setStatus(toStringValue(row.get("project_status")));

                LocalDate startDate = toLocalDate(row.get("project_start_date"));
                if (startDate != null) {
                    vo.setStartDate(startDate.atStartOfDay());
                }
                LocalDate endDate = toLocalDate(row.get("project_end_date"));
                if (endDate != null) {
                    vo.setEndDate(endDate.atStartOfDay());
                }
                vo.setCreatedAt(toLocalDateTime(row.get("project_created_at")));
                projectVOs.add(vo);

                // 构建Project对象用于统计
                Project p = new Project();
                p.setId(projectId);
                p.setName(toStringValue(row.get("project_name")));
                p.setStatus(toStringValue(row.get("project_status")));
                p.setStartDate(startDate);
                p.setEndDate(endDate);
                p.setCreatedAt(toLocalDateTime(row.get("project_created_at")));
                projects.add(p);
            }
        }
        detailVO.setProjects(projectVOs);

        // 解析客户偏好
        if (StringUtils.isNotBlank(client.getPreferences())) {
            Map<String, Object> preferences = JSON.parseObject(
                client.getPreferences(),
                Map.class
            );
            detailVO.setPreferences(preferences);
        }

        // 统计项目数据
        ClientDetailVO.ProjectStatistics stats = calculateProjectStats(projects);
        detailVO.setProjectStats(stats);

        return detailVO;
    }

    /**
     * 从查询结果行构建Client对象
     */
    private Client buildClientFromRow(Map<String, Object> row) {
        Client client = new Client();
        client.setId(toLong(row.get("id")));
        client.setName(toStringValue(row.get("name")));
        client.setEmails(toStringValue(row.get("emails")));
        client.setContactNumbers(toStringValue(row.get("contact_numbers")));
        client.setJobTitle(toStringValue(row.get("job_title")));
        client.setOrganization(toStringValue(row.get("organization")));
        client.setIndustry(toStringValue(row.get("industry")));
        client.setStrategicLevel(toStringValue(row.get("strategic_level")));
        client.setHealthScore(toInteger(row.get("health_score")));
        client.setPreferences(toStringValue(row.get("preferences")));
        client.setTags(toStringValue(row.get("tags")));
        client.setUserId(toLong(row.get("user_id")));
        client.setCreatorId(toLong(row.get("creator_id")));
        client.setRemark(toStringValue(row.get("remark")));
        client.setCreatedAt(toLocalDateTime(row.get("created_at")));
        client.setUpdatedAt(toLocalDateTime(row.get("updated_at")));
        return client;
    }
    
    @Override
    public ClientInsightVO getClientInsights(Long id, Long userId) {
        ClientAccessContext accessContext = resolveAccessibleClientContext(id, userId);
        if (accessContext.legacyPerson()) {
            return buildLegacyClientInsights(accessContext.client());
        }
        // 一次查询获取客户及项目数据（解决N+1问题）
        List<Map<String, Object>> clientWithProjects = clientMapper.selectClientWithProjects(id);
        if (clientWithProjects.isEmpty()) {
            throw new RuntimeException("客户不存在");
        }

        // 构建客户和项目对象
        Map<String, Object> firstRow = clientWithProjects.get(0);
        Client client = buildClientFromRow(firstRow);

        List<Project> projects = new ArrayList<>();
        for (Map<String, Object> row : clientWithProjects) {
            Long projectId = toLong(row.get("project_id"));
            if (projectId != null) {
                Project p = new Project();
                p.setId(projectId);
                p.setName(toStringValue(row.get("project_name")));
                p.setStatus(toStringValue(row.get("project_status")));
                p.setStartDate(toLocalDate(row.get("project_start_date")));
                p.setEndDate(toLocalDate(row.get("project_end_date")));
                p.setCreatedAt(toLocalDateTime(row.get("project_created_at")));
                p.setClientId(id);
                projects.add(p);
            }
        }

        ClientInsightVO insightVO = new ClientInsightVO();
        insightVO.setClientId(id);
        insightVO.setClientName(client.getName());

        // 分析客户偏好
        insightVO.setPreferences(analyzePreferences(client, projects));

        // 识别风险
        insightVO.setRisks(analyzeRisks(client, projects));

        // 识别机会
        insightVO.setOpportunities(analyzeOpportunities(client, projects));

        // 生成沟通建议
        insightVO.setCommunicationTips(generateCommunicationTips(client, projects));

        // 分析项目模式
        insightVO.setProjectPattern(analyzeProjectPattern(projects));

        return insightVO;
    }
    
    @Override
    public void updateHealthScore(Long id, Long userId) {
        Client client = requireAccessibleClient(id, userId);
        
        // 查询客户的项目
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Project::getClientId, id);
        List<Project> projects = projectMapper.selectList(wrapper);
        
        // 计算健康分
        int healthScore = calculateHealthScore(client, projects);
        
        // 更新健康分
        clientMapper.updateHealthScore(id, healthScore);
        
        log.info("更新客户健康分: clientId={}, healthScore={}", id, healthScore);
    }
    
    @Override
    public void learnClientPreferences(Long clientId, Long projectId) {
        Client client = clientMapper.selectById(clientId);
        if (client == null) return;

        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Project::getClientId, clientId);
        List<Project> projects = projectMapper.selectList(wrapper);

        if (projects.isEmpty()) return;

        // 提取项目类型频率
        Map<String, Long> typeFreq = projects.stream()
            .filter(p -> StringUtils.isNotBlank(p.getType()))
            .collect(Collectors.groupingBy(Project::getType, Collectors.counting()));

        // 预算范围
        DoubleSummaryStatistics budgetStats = projects.stream()
            .filter(p -> p.getBudget() != null)
            .mapToDouble(p -> p.getBudget().doubleValue())
            .summaryStatistics();

        Map<String, Object> preferences = new HashMap<>();
        preferences.put("projectTypeFrequency", typeFreq);
        if (budgetStats.getCount() > 0) {
            preferences.put("budgetMin", budgetStats.getMin());
            preferences.put("budgetMax", budgetStats.getMax());
            preferences.put("budgetAvg", budgetStats.getAverage());
        }

        client.setPreferences(JSON.toJSONString(preferences));
        clientMapper.updateById(client);
        log.info("学习客户偏好完成: clientId={}, projectId={}", clientId, projectId);
    }
    
    @Override
    public List<Client> searchByTags(List<String> tags, Long userId) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }

        List<String> normalizedTags = tags.stream()
            .filter(StringUtils::isNotBlank)
            .map(String::trim)
            .distinct()
            .collect(Collectors.toList());

        if (normalizedTags.isEmpty()) {
            return List.of();
        }

        return clientMapper.selectByTags(normalizedTags).stream()
            .filter(client -> hasClientAccess(client, userId))
            .collect(Collectors.toList());
    }
    
    @Override
    public List<Object> getClientActivities(Long id, Long userId) {
        requireAccessibleClient(id, userId);
        List<Map<String, Object>> activities = clientMapper.selectClientActivities(id);
        return new ArrayList<>(activities);
    }
    
    // ========== 私有辅助方法 ==========
    
    private ClientVO convertToVO(Client client) {
        ClientVO vo = new ClientVO();
        BeanUtils.copyProperties(client, vo);
        
        // 解析 JSON 字段
        if (StringUtils.isNotBlank(client.getEmails())) {
            vo.setEmailList(JSON.parseArray(client.getEmails(), String.class));
        }
        if (StringUtils.isNotBlank(client.getContactNumbers())) {
            vo.setContactNumberList(JSON.parseArray(client.getContactNumbers(), String.class));
        }
        if (StringUtils.isNotBlank(client.getTags())) {
            vo.setTags(JSON.parseArray(client.getTags(), String.class));
        }
        
        return vo;
    }

    private ClientDetailVO buildLegacyClientDetail(Client client) {
        ClientDetailVO detailVO = new ClientDetailVO();
        detailVO.setClient(convertToVO(client));
        detailVO.setProjects(List.of());
        detailVO.setRecentActivities(List.of());
        detailVO.setPreferences(Map.of());

        ClientDetailVO.ProjectStatistics stats = new ClientDetailVO.ProjectStatistics();
        stats.setTotal(0);
        stats.setInProgress(0);
        stats.setCompleted(0);
        stats.setDelayed(0);
        stats.setAvgDuration(0D);
        stats.setAvgBudget(0D);
        detailVO.setProjectStats(stats);
        return detailVO;
    }

    private ClientInsightVO buildLegacyClientInsights(Client client) {
        ClientInsightVO insightVO = new ClientInsightVO();
        insightVO.setClientId(client.getId());
        insightVO.setClientName(client.getName());
        insightVO.setPreferences(List.of());
        insightVO.setRisks(List.of());
        insightVO.setOpportunities(List.of());
        insightVO.setCommunicationTips(List.of("当前记录仍来自旧联系人资料，建议补齐客户档案后再继续经营分析。"));
        insightVO.setProjectPattern(new ClientInsightVO.ProjectPattern());
        return insightVO;
    }
    
    private ClientDetailVO.ProjectStatistics calculateProjectStats(List<Project> projects) {
        ClientDetailVO.ProjectStatistics stats = new ClientDetailVO.ProjectStatistics();
        
        stats.setTotal(projects.size());
        stats.setInProgress((int) projects.stream()
            .filter(p -> "进行中".equals(p.getStatus())).count());
        stats.setCompleted((int) projects.stream()
            .filter(p -> "已完成".equals(p.getStatus())).count());
        stats.setDelayed((int) projects.stream()
            .filter(p -> "延期".equals(p.getStatus())).count());

        // 计算平均周期（已完成项目的平均天数）
        List<Project> completed = projects.stream()
            .filter(p -> "已完成".equals(p.getStatus()) && p.getStartDate() != null && p.getEndDate() != null)
            .collect(Collectors.toList());
        if (!completed.isEmpty()) {
            double avgDays = completed.stream()
                .mapToLong(p -> ChronoUnit.DAYS.between(p.getStartDate(), p.getEndDate()))
                .average().orElse(0);
            stats.setAvgDuration(avgDays);
        }

        // 计算平均预算
        List<Project> withBudget = projects.stream()
            .filter(p -> p.getBudget() != null && p.getBudget().compareTo(BigDecimal.ZERO) > 0)
            .collect(Collectors.toList());
        if (!withBudget.isEmpty()) {
            double avgBudget = withBudget.stream()
                .mapToDouble(p -> p.getBudget().doubleValue())
                .average().orElse(0);
            stats.setAvgBudget(avgBudget);
        }
        
        return stats;
    }
    
    private int calculateHealthScore(Client client, List<Project> projects) {
        // 基础分 80
        int score = 80;
        
        // 根据项目成功率调整
        if (!projects.isEmpty()) {
            long successCount = projects.stream()
                .filter(p -> "已完成".equals(p.getStatus())).count();
            double successRate = (double) successCount / projects.size();
            score += (int) (successRate * 20) - 10;
        }
        
        // 根据延期项目数调整
        long delayedCount = projects.stream()
            .filter(p -> "延期".equals(p.getStatus())).count();
        score -= delayedCount * 5;
        
        // 确保分数在 0-100 之间
        return Math.max(0, Math.min(100, score));
    }
    
    private List<ClientInsightVO.Insight> analyzePreferences(Client client, List<Project> projects) {
        try {
            List<ClientCommunication> comms = getRecentCommunications(client.getId());
            String context = buildClientContext(client, projects, comms);
            String prompt = "你是一个CRM分析专家。基于以下客户信息，分析客户偏好。\n\n" + context +
                "\n\n请返回JSON数组格式，每个元素包含 content(偏好描述) 和 confidence(0-1的置信度)。" +
                "\n示例: [{\"content\":\"偏好大型项目\",\"confidence\":0.8}]\n只返回JSON，不要其他内容。";
            String json = callQwenForJson(prompt);
            return parseInsightList(json, "preferences");
        } catch (Exception e) {
            log.error("AI分析客户偏好失败: clientId={}", client.getId(), e);
            return List.of();
        }
    }

    private List<ClientInsightVO.Insight> analyzeRisks(Client client, List<Project> projects) {
        try {
            List<ClientCommunication> comms = getRecentCommunications(client.getId());
            String context = buildClientContext(client, projects, comms);
            String prompt = "你是一个CRM风险分析专家。基于以下客户信息，识别潜在风险。\n\n" + context +
                "\n\n请返回JSON数组格式，每个元素包含 content(风险描述) 和 confidence(0-1的置信度)。" +
                "\n示例: [{\"content\":\"项目延期风险较高\",\"confidence\":0.7}]\n只返回JSON，不要其他内容。";
            String json = callQwenForJson(prompt);
            return parseInsightList(json, "risks");
        } catch (Exception e) {
            log.error("AI分析客户风险失败: clientId={}", client.getId(), e);
            return List.of();
        }
    }

    private List<ClientInsightVO.Insight> analyzeOpportunities(Client client, List<Project> projects) {
        try {
            List<ClientCommunication> comms = getRecentCommunications(client.getId());
            String context = buildClientContext(client, projects, comms);
            String prompt = "你是一个CRM商机分析专家。基于以下客户信息，识别潜在商业机会。\n\n" + context +
                "\n\n请返回JSON数组格式，每个元素包含 content(机会描述) 和 confidence(0-1的置信度)。" +
                "\n示例: [{\"content\":\"可拓展新业务线\",\"confidence\":0.75}]\n只返回JSON，不要其他内容。";
            String json = callQwenForJson(prompt);
            return parseInsightList(json, "opportunities");
        } catch (Exception e) {
            log.error("AI分析客户机会失败: clientId={}", client.getId(), e);
            return List.of();
        }
    }

    private List<String> generateCommunicationTips(Client client, List<Project> projects) {
        try {
            List<ClientCommunication> comms = getRecentCommunications(client.getId());
            String context = buildClientContext(client, projects, comms);
            String prompt = "你是一个CRM沟通顾问。基于以下客户信息，生成3-5条沟通建议。\n\n" + context +
                "\n\n请返回JSON字符串数组格式。\n示例: [\"建议定期电话回访\",\"关注客户预算变化\"]\n只返回JSON，不要其他内容。";
            String json = callQwenForJson(prompt);
            if (StringUtils.isBlank(json)) return List.of();
            return JSON.parseArray(json, String.class);
        } catch (Exception e) {
            log.error("AI生成沟通建议失败: clientId={}", client.getId(), e);
            return List.of();
        }
    }
    
    private ClientInsightVO.ProjectPattern analyzeProjectPattern(List<Project> projects) {
        ClientInsightVO.ProjectPattern pattern = new ClientInsightVO.ProjectPattern();
        if (projects.isEmpty()) return pattern;

        // 偏好项目类型：最高频
        projects.stream()
            .filter(p -> StringUtils.isNotBlank(p.getType()))
            .collect(Collectors.groupingBy(Project::getType, Collectors.counting()))
            .entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .ifPresent(e -> pattern.setPreferredProjectType(e.getKey()));

        // 平均决策天数：创建到开始的平均天数
        List<Project> withDates = projects.stream()
            .filter(p -> p.getCreatedAt() != null && p.getStartDate() != null)
            .collect(Collectors.toList());
        if (!withDates.isEmpty()) {
            double avgDays = withDates.stream()
                .mapToLong(p -> ChronoUnit.DAYS.between(p.getCreatedAt().toLocalDate(), p.getStartDate()))
                .average().orElse(0);
            pattern.setAvgDecisionDays((int) Math.max(0, avgDays));
        }

        // 预算敏感度：实际成本 vs 预算的偏差率
        List<Project> withBoth = projects.stream()
            .filter(p -> p.getBudget() != null && p.getActualCost() != null
                    && p.getBudget().compareTo(BigDecimal.ZERO) > 0)
            .collect(Collectors.toList());
        if (!withBoth.isEmpty()) {
            double avgDeviation = withBoth.stream()
                .mapToDouble(p -> Math.abs(p.getActualCost().subtract(p.getBudget()).doubleValue())
                        / p.getBudget().doubleValue())
                .average().orElse(0);
            if (avgDeviation < 0.1) pattern.setBudgetSensitivity("low");
            else if (avgDeviation < 0.3) pattern.setBudgetSensitivity("medium");
            else pattern.setBudgetSensitivity("high");
        }

        // 需求变更频率：基于平均 riskCount
        OptionalDouble avgRisk = projects.stream()
            .filter(p -> p.getRiskCount() != null)
            .mapToInt(Project::getRiskCount)
            .average();
        if (avgRisk.isPresent()) {
            if (avgRisk.getAsDouble() < 2) pattern.setChangeFrequency("low");
            else if (avgRisk.getAsDouble() < 5) pattern.setChangeFrequency("medium");
            else pattern.setChangeFrequency("high");
        }

        // 偏好沟通方式和会议时间：从沟通记录统计
        if (!projects.isEmpty()) {
            Long clientId = projects.get(0).getClientId();
            if (clientId != null) {
                List<ClientCommunication> comms = getRecentCommunications(clientId);
                if (!comms.isEmpty()) {
                    comms.stream()
                        .filter(c -> StringUtils.isNotBlank(c.getCommMethod()))
                        .collect(Collectors.groupingBy(ClientCommunication::getCommMethod, Collectors.counting()))
                        .entrySet().stream()
                        .max(Map.Entry.comparingByValue())
                        .ifPresent(e -> pattern.setPreferredCommunication(e.getKey()));

                    comms.stream()
                        .filter(c -> c.getCommTime() != null)
                        .collect(Collectors.groupingBy(c -> {
                            int hour = c.getCommTime().getHour();
                            if (hour < 12) return "上午";
                            else if (hour < 18) return "下午";
                            else return "晚上";
                        }, Collectors.counting()))
                        .entrySet().stream()
                        .max(Map.Entry.comparingByValue())
                        .ifPresent(e -> pattern.setPreferredMeetingTime(e.getKey()));
                }
            }
        }

        return pattern;
    }

    // ========== AI 辅助方法 ==========

    private List<ClientCommunication> getRecentCommunications(Long clientId) {
        LambdaQueryWrapper<ClientCommunication> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ClientCommunication::getClientId, clientId)
               .orderByDesc(ClientCommunication::getCreatedAt)
               .last("LIMIT 10");
        return clientCommunicationMapper.selectList(wrapper);
    }

    private String buildClientContext(Client client, List<Project> projects, List<ClientCommunication> comms) {
        StringBuilder sb = new StringBuilder();
        sb.append("## 客户信息\n");
        sb.append("名称: ").append(client.getName()).append("\n");
        if (StringUtils.isNotBlank(client.getOrganization())) {
            sb.append("组织: ").append(client.getOrganization()).append("\n");
        }
        if (StringUtils.isNotBlank(client.getIndustry())) {
            sb.append("行业: ").append(client.getIndustry()).append("\n");
        }
        sb.append("战略等级: ").append(client.getStrategicLevel()).append("\n");
        sb.append("健康分: ").append(client.getHealthScore()).append("\n");

        sb.append("\n## 项目历史 (共").append(projects.size()).append("个)\n");
        for (Project p : projects) {
            sb.append("- ").append(p.getName())
              .append(" | 类型:").append(p.getType())
              .append(" | 状态:").append(p.getStatus());
            if (p.getBudget() != null) sb.append(" | 预算:").append(p.getBudget());
            sb.append("\n");
        }

        if (!comms.isEmpty()) {
            sb.append("\n## 最近沟通记录\n");
            for (ClientCommunication c : comms) {
                sb.append("- [").append(c.getCommMethod()).append("] ")
                  .append(c.getSummary() != null ? c.getSummary() : "")
                  .append("\n");
            }
        }

        return sb.toString();
    }

    private String callQwenForJson(String prompt) {
        String response = qwenService.chat(prompt);
        if (StringUtils.isBlank(response)) return "";
        // 提取 JSON 部分
        int startArr = response.indexOf("[");
        int endArr = response.lastIndexOf("]");
        if (startArr >= 0 && endArr > startArr) {
            return response.substring(startArr, endArr + 1);
        }
        int startObj = response.indexOf("{");
        int endObj = response.lastIndexOf("}");
        if (startObj >= 0 && endObj > startObj) {
            return response.substring(startObj, endObj + 1);
        }
        return response;
    }

    private List<ClientInsightVO.Insight> parseInsightList(String json, String source) {
        if (StringUtils.isBlank(json)) return List.of();
        try {
            List<Map> items = JSON.parseArray(json, Map.class);
            return items.stream().map(item -> {
                ClientInsightVO.Insight insight = new ClientInsightVO.Insight();
                insight.setContent(String.valueOf(item.getOrDefault("content", "")));
                Object conf = item.get("confidence");
                if (conf instanceof Number) {
                    insight.setConfidence(((Number) conf).doubleValue());
                } else {
                    insight.setConfidence(0.5);
                }
                insight.setSource(source);
                return insight;
            }).collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("解析AI洞察JSON失败: source={}, json={}", source, json, e);
            return List.of();
        }
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String str && StringUtils.isNotBlank(str)) {
            return Long.parseLong(str.trim());
        }
        return null;
    }

    private Integer toInteger(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String str && StringUtils.isNotBlank(str)) {
            return Integer.parseInt(str.trim());
        }
        return null;
    }

    private String toStringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private LocalDate toLocalDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime.toLocalDate();
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().toLocalDate();
        }
        if (value instanceof Date date) {
            return Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
        }
        if (value instanceof String str && StringUtils.isNotBlank(str)) {
            String normalized = str.trim();
            if (normalized.contains("T")) {
                return LocalDateTime.parse(normalized).toLocalDate();
            }
            return LocalDate.parse(normalized);
        }
        return null;
    }

    private LocalDateTime toLocalDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime;
        }
        if (value instanceof LocalDate localDate) {
            return localDate.atStartOfDay();
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate().atStartOfDay();
        }
        if (value instanceof Date date) {
            return Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).toLocalDateTime();
        }
        if (value instanceof String str && StringUtils.isNotBlank(str)) {
            String normalized = str.trim().replace(" ", "T");
            if (normalized.length() == 10) {
                return LocalDate.parse(normalized).atStartOfDay();
            }
            return LocalDateTime.parse(normalized);
        }
        return null;
    }

    private void applyAccessibleClientFilter(LambdaQueryWrapper<Client> wrapper, Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            return;
        }
        if (userId == null) {
            wrapper.isNull(Client::getId);
            return;
        }
        wrapper.and(w -> w.eq(Client::getUserId, userId).or().eq(Client::getCreatorId, userId));
    }

    private Client requireAccessibleClient(Long clientId, Long userId) {
        Client client = clientMapper.selectById(clientId);
        if (client == null) {
            throw new RuntimeException("客户不存在");
        }
        if (!hasClientAccess(client, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return client;
    }

    private ClientAccessContext resolveAccessibleClientContext(Long clientId, Long userId) {
        Client client = clientMapper.selectById(clientId);
        if (client != null) {
            if (!hasClientAccess(client, userId)) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
            return new ClientAccessContext(client, false);
        }

        Person person = resolveAccessiblePerson(clientId, userId);
        if (person != null) {
            log.info("客户接口兼容旧联系人ID: clientId={}, userId={}", clientId, userId);
            return new ClientAccessContext(buildLegacyClientFromPerson(person), true);
        }

        throw new RuntimeException("客户不存在");
    }

    private Person resolveAccessiblePerson(Long personId, Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            return personMapper.selectById(personId);
        }
        if (userId == null) {
            return null;
        }

        LambdaQueryWrapper<Person> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Person::getId, personId).eq(Person::getUserId, userId);
        return personMapper.selectOne(wrapper);
    }

    private Client buildLegacyClientFromPerson(Person person) {
        Client client = new Client();
        client.setId(person.getId());
        client.setName(person.getName());
        client.setJobTitle(person.getJobTitle());
        client.setUserId(person.getUserId());
        client.setCreatorId(person.getUserId());
        client.setStrategicLevel("B");
        client.setHealthScore(80);
        client.setPreferences("{}");
        client.setTags("[]");
        client.setCreatedAt(person.getCreatedAt());
        client.setUpdatedAt(person.getUpdatedAt());

        if (person.getEmails() != null && !person.getEmails().isEmpty()) {
            client.setEmails(JSON.toJSONString(person.getEmails()));
        }
        if (person.getContactNumbers() != null && !person.getContactNumbers().isEmpty()) {
            client.setContactNumbers(JSON.toJSONString(person.getContactNumbers()));
        }

        return client;
    }

    private boolean hasClientAccess(Client client, Long userId) {
        if (client == null) {
            return false;
        }
        if (adminAccessService.hasGlobalAccess(userId)) {
            return true;
        }
        if (userId == null) {
            return false;
        }
        return Objects.equals(client.getUserId(), userId) || Objects.equals(client.getCreatorId(), userId);
    }

    private Long resolveOwnerId(ClientDTO dto, Long currentUserId) {
        if (adminAccessService.hasGlobalAccess(currentUserId) && dto.getUserId() != null) {
            return dto.getUserId();
        }
        return currentUserId;
    }

    private record ClientAccessContext(Client client, boolean legacyPerson) {
    }
}
