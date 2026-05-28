package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.entity.*;
import com.projectpilot.mapper.*;
import com.projectpilot.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 仪表盘服务实现
 */
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final LeadMapper leadMapper;
    private final PersonMapper personMapper;
    private final OrganizationMapper organizationMapper;
    private final QuoteMapper quoteMapper;
    private final ProductMapper productMapper;
    private final LeadStageMapper leadStageMapper;
    private final LeadSourceMapper leadSourceMapper;
    private final LeadTypeMapper leadTypeMapper;

    @Override
    public Map<String, Object> getOverallStats(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> stats = new HashMap<>();

        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.plusDays(1).atStartOfDay() : null;

        // 线索统计
        LambdaQueryWrapper<Lead> leadWrapper = new LambdaQueryWrapper<>();
        if (startDateTime != null) leadWrapper.ge(Lead::getCreatedAt, startDateTime);
        if (endDateTime != null) leadWrapper.lt(Lead::getCreatedAt, endDateTime);
        Long totalLeads = leadMapper.selectCount(leadWrapper);

        // 平均线索价值
        List<Lead> leads = leadMapper.selectList(leadWrapper);
        BigDecimal avgLeadValue = BigDecimal.ZERO;
        if (!leads.isEmpty()) {
            BigDecimal totalValue = leads.stream()
                    .filter(l -> l.getLeadValue() != null)
                    .map(Lead::getLeadValue)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            long leadsWithValue = leads.stream().filter(l -> l.getLeadValue() != null).count();
            if (leadsWithValue > 0) {
                avgLeadValue = totalValue.divide(BigDecimal.valueOf(leadsWithValue), 2, RoundingMode.HALF_UP);
            }
        }

        // 每日平均线索数
        long days = startDate != null && endDate != null ?
                ChronoUnit.DAYS.between(startDate, endDate) + 1 : 30;
        double avgLeadsPerDay = days > 0 ? (double) totalLeads / days : 0;

        // 报价统计
        LambdaQueryWrapper<Quote> quoteWrapper = new LambdaQueryWrapper<>();
        if (startDateTime != null) quoteWrapper.ge(Quote::getCreatedAt, startDateTime);
        if (endDateTime != null) quoteWrapper.lt(Quote::getCreatedAt, endDateTime);
        Long totalQuotations = quoteMapper.selectCount(quoteWrapper);

        // 联系人统计
        LambdaQueryWrapper<Person> personWrapper = new LambdaQueryWrapper<>();
        if (startDateTime != null) personWrapper.ge(Person::getCreatedAt, startDateTime);
        if (endDateTime != null) personWrapper.lt(Person::getCreatedAt, endDateTime);
        Long totalPersons = personMapper.selectCount(personWrapper);

        // 组织统计
        LambdaQueryWrapper<Organization> orgWrapper = new LambdaQueryWrapper<>();
        if (startDateTime != null) orgWrapper.ge(Organization::getCreatedAt, startDateTime);
        if (endDateTime != null) orgWrapper.lt(Organization::getCreatedAt, endDateTime);
        Long totalOrganizations = organizationMapper.selectCount(orgWrapper);

        // 构建返回数据（包含progress模拟值，实际应与上期对比计算）
        stats.put("averageLeadValue", buildStatItem(avgLeadValue.doubleValue(), 0.0));
        stats.put("totalLeads", buildStatItem(totalLeads, 0.0));
        stats.put("averageLeadsPerDay", buildStatItem(Math.round(avgLeadsPerDay * 10) / 10.0, 0.0));
        stats.put("totalQuotations", buildStatItem(totalQuotations, 0.0));
        stats.put("totalPersons", buildStatItem(totalPersons, 0.0));
        stats.put("totalOrganizations", buildStatItem(totalOrganizations, 0.0));

        return stats;
    }

    @Override
    public Map<String, Object> getRevenueStats(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> data = new HashMap<>();

        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.plusDays(1).atStartOfDay() : null;

        // 赢单营收 (status=1)
        LambdaQueryWrapper<Lead> wonWrapper = new LambdaQueryWrapper<>();
        wonWrapper.eq(Lead::getStatus, 1);
        if (startDateTime != null) wonWrapper.ge(Lead::getClosedAt, startDateTime);
        if (endDateTime != null) wonWrapper.lt(Lead::getClosedAt, endDateTime);
        List<Lead> wonLeads = leadMapper.selectList(wonWrapper);
        BigDecimal wonRevenue = wonLeads.stream()
                .filter(l -> l.getLeadValue() != null)
                .map(Lead::getLeadValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 输单营收 (status=2)
        LambdaQueryWrapper<Lead> lostWrapper = new LambdaQueryWrapper<>();
        lostWrapper.eq(Lead::getStatus, 2);
        if (startDateTime != null) lostWrapper.ge(Lead::getClosedAt, startDateTime);
        if (endDateTime != null) lostWrapper.lt(Lead::getClosedAt, endDateTime);
        List<Lead> lostLeads = leadMapper.selectList(lostWrapper);
        BigDecimal lostRevenue = lostLeads.stream()
                .filter(l -> l.getLeadValue() != null)
                .map(Lead::getLeadValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        data.put("wonRevenue", buildStatItem(wonRevenue.doubleValue(), 0.0));
        data.put("lostRevenue", buildStatItem(lostRevenue.doubleValue(), 0.0));

        return data;
    }

    @Override
    public Map<String, Object> getTotalLeadsStats(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> data = new HashMap<>();

        // 默认最近6个月
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.minusMonths(6);

        List<Map<String, Object>> all = new ArrayList<>();
        List<Map<String, Object>> won = new ArrayList<>();
        List<Map<String, Object>> lost = new ArrayList<>();

        LocalDate current = start.withDayOfMonth(1);
        while (!current.isAfter(end)) {
            LocalDate monthStart = current;
            LocalDate monthEnd = current.plusMonths(1).minusDays(1);
            String label = current.getMonthValue() + "月";

            LocalDateTime startDt = monthStart.atStartOfDay();
            LocalDateTime endDt = monthEnd.plusDays(1).atStartOfDay();

            // 全部线索
            LambdaQueryWrapper<Lead> allWrapper = new LambdaQueryWrapper<>();
            allWrapper.ge(Lead::getCreatedAt, startDt).lt(Lead::getCreatedAt, endDt);
            Long allCount = leadMapper.selectCount(allWrapper);

            // 赢单线索
            LambdaQueryWrapper<Lead> wonWrapper = new LambdaQueryWrapper<>();
            wonWrapper.eq(Lead::getStatus, 1)
                    .ge(Lead::getClosedAt, startDt).lt(Lead::getClosedAt, endDt);
            Long wonCount = leadMapper.selectCount(wonWrapper);

            // 输单线索
            LambdaQueryWrapper<Lead> lostWrapper = new LambdaQueryWrapper<>();
            lostWrapper.eq(Lead::getStatus, 2)
                    .ge(Lead::getClosedAt, startDt).lt(Lead::getClosedAt, endDt);
            Long lostCount = leadMapper.selectCount(lostWrapper);

            all.add(buildChartItem(label, allCount));
            won.add(buildChartItem(label, wonCount));
            lost.add(buildChartItem(label, lostCount));

            current = current.plusMonths(1);
        }

        data.put("all", all);
        data.put("won", won);
        data.put("lost", lost);

        return data;
    }

    @Override
    public List<Map<String, Object>> getTopProducts(LocalDate startDate, LocalDate endDate, int limit) {
        // 简化实现：返回所有产品按价格排序
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Product::getPrice).last("LIMIT " + limit);

        List<Product> products = productMapper.selectList(wrapper);
        List<Map<String, Object>> result = new ArrayList<>();

        for (Product product : products) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", product.getName());
            item.put("sales", product.getQuantity() != null ? product.getQuantity() : 0);
            item.put("revenue", product.getPrice() != null ? product.getPrice().doubleValue() : 0);
            result.add(item);
        }

        return result;
    }

    @Override
    public List<Map<String, Object>> getTopPersons(LocalDate startDate, LocalDate endDate, int limit) {
        // 返回关联线索价值最高的联系人
        List<Person> persons = personMapper.selectList(
                new LambdaQueryWrapper<Person>().last("LIMIT " + limit));

        List<Map<String, Object>> result = new ArrayList<>();

        for (Person person : persons) {
            // 计算该联系人关联的线索总价值
            LambdaQueryWrapper<Lead> leadWrapper = new LambdaQueryWrapper<>();
            leadWrapper.eq(Lead::getPersonId, person.getId());
            List<Lead> leads = leadMapper.selectList(leadWrapper);

            BigDecimal totalValue = leads.stream()
                    .filter(l -> l.getLeadValue() != null)
                    .map(Lead::getLeadValue)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> item = new HashMap<>();
            item.put("name", person.getName());
            // 获取组织名称
            String company = "";
            if (person.getOrganizationId() != null) {
                Organization org = organizationMapper.selectById(person.getOrganizationId());
                if (org != null) {
                    company = org.getName();
                }
            }
            item.put("company", company);
            item.put("totalValue", totalValue.doubleValue());
            result.add(item);
        }

        // 按总价值排序
        result.sort((a, b) -> Double.compare(
                (Double) b.get("totalValue"),
                (Double) a.get("totalValue")));

        return result;
    }

    @Override
    public List<Map<String, Object>> getLeadsByStages(LocalDate startDate, LocalDate endDate) {
        List<LeadStage> stages = leadStageMapper.selectList(
                new LambdaQueryWrapper<LeadStage>().orderByAsc(LeadStage::getSortOrder));

        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.plusDays(1).atStartOfDay() : null;

        List<Map<String, Object>> result = new ArrayList<>();

        for (LeadStage stage : stages) {
            LambdaQueryWrapper<Lead> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Lead::getLeadStageId, stage.getId());
            if (startDateTime != null) wrapper.ge(Lead::getCreatedAt, startDateTime);
            if (endDateTime != null) wrapper.lt(Lead::getCreatedAt, endDateTime);

            Long count = leadMapper.selectCount(wrapper);

            Map<String, Object> item = new HashMap<>();
            item.put("stage", stage.getName());
            item.put("count", count);
            result.add(item);
        }

        return result;
    }

    @Override
    public List<Map<String, Object>> getRevenueBySources(LocalDate startDate, LocalDate endDate) {
        List<LeadSource> sources = leadSourceMapper.selectList(null);

        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.plusDays(1).atStartOfDay() : null;

        List<Map<String, Object>> result = new ArrayList<>();

        for (LeadSource source : sources) {
            LambdaQueryWrapper<Lead> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Lead::getLeadSourceId, source.getId())
                    .eq(Lead::getStatus, 1); // 只计算赢单
            if (startDateTime != null) wrapper.ge(Lead::getClosedAt, startDateTime);
            if (endDateTime != null) wrapper.lt(Lead::getClosedAt, endDateTime);

            List<Lead> leads = leadMapper.selectList(wrapper);
            BigDecimal revenue = leads.stream()
                    .filter(l -> l.getLeadValue() != null)
                    .map(Lead::getLeadValue)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> item = new HashMap<>();
            item.put("source", source.getName());
            item.put("revenue", revenue.doubleValue());
            result.add(item);
        }

        // 按营收排序
        result.sort((a, b) -> Double.compare(
                (Double) b.get("revenue"),
                (Double) a.get("revenue")));

        return result;
    }

    @Override
    public List<Map<String, Object>> getRevenueByTypes(LocalDate startDate, LocalDate endDate) {
        List<LeadType> types = leadTypeMapper.selectList(null);

        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.plusDays(1).atStartOfDay() : null;

        List<Map<String, Object>> result = new ArrayList<>();

        for (LeadType type : types) {
            LambdaQueryWrapper<Lead> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Lead::getLeadTypeId, type.getId())
                    .eq(Lead::getStatus, 1);
            if (startDateTime != null) wrapper.ge(Lead::getClosedAt, startDateTime);
            if (endDateTime != null) wrapper.lt(Lead::getClosedAt, endDateTime);

            List<Lead> leads = leadMapper.selectList(wrapper);
            BigDecimal revenue = leads.stream()
                    .filter(l -> l.getLeadValue() != null)
                    .map(Lead::getLeadValue)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> item = new HashMap<>();
            item.put("type", type.getName());
            item.put("revenue", revenue.doubleValue());
            result.add(item);
        }

        result.sort((a, b) -> Double.compare(
                (Double) b.get("revenue"),
                (Double) a.get("revenue")));

        return result;
    }

    private Map<String, Object> buildStatItem(Object total, Double progress) {
        Map<String, Object> item = new HashMap<>();
        item.put("total", total);
        item.put("progress", progress);
        return item;
    }

    private Map<String, Object> buildChartItem(String label, Long count) {
        Map<String, Object> item = new HashMap<>();
        item.put("label", label);
        item.put("count", count);
        return item;
    }
}
