package com.projectpilot.service.impl;

import com.projectpilot.service.GlobalAiAssistantService;
import com.projectpilot.service.ai.QwenService;
import com.projectpilot.service.ai.AiActionContext;
import com.projectpilot.service.ai.AiActionExecutionService;
import com.projectpilot.service.ai.AiToolSchemas;
import com.projectpilot.service.cache.ReportCacheService;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.vo.AiExecutionResult;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.mapper.*;
import com.projectpilot.entity.*;
import com.projectpilot.vo.TaskStatsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GlobalAiAssistantServiceImpl implements GlobalAiAssistantService {

    private final QwenService qwenService;
    private final AiActionExecutionService aiActionExecutionService;
    private final ReportCacheService reportCacheService;
    private final AiConversationMapper conversationMapper;
    private final ProjectMapper projectMapper;
    private final ClientMapper clientMapper;
    private final TaskMapper taskMapper;
    private final KbDocumentMapper documentMapper;
    private final RiskMapper riskMapper;
    private final LeadMapper leadMapper;
    private final QuoteMapper quoteMapper;
    private final AdminAccessService adminAccessService;

    // AI能力定义
    private static final List<Map<String, Object>> AI_CAPABILITIES = Arrays.asList(
        Map.of("id", "chat", "name", "智能对话", "description", "自然语言交互，回答问题"),
        Map.of("id", "report", "name", "报告生成", "description", "自动生成各类项目报告"),
        Map.of("id", "analysis", "name", "数据分析", "description", "深度分析项目数据"),
        Map.of("id", "predict", "name", "预测分析", "description", "预测项目趋势和风险"),
        Map.of("id", "recommend", "name", "智能推荐", "description", "提供个性化建议"),
        Map.of("id", "query", "name", "自然语言查询", "description", "用自然语言查询数据"),
        Map.of("id", "automate", "name", "自动化建议", "description", "发现可自动化的任务"),
        Map.of("id", "summarize", "name", "内容总结", "description", "快速总结文档和会议")
    );

    private enum QuickIntent {
        NONE,
        TODO_QUERY,
        PROJECT_STATUS_OVERVIEW,
        DASHBOARD_OVERVIEW
    }

    @Override
    public Map<String, Object> chat(Long userId, String message, String sessionId, String context) {
        // 保存用户消息
        saveConversation(userId, sessionId, "user", message);

        QuickIntent quickIntent = detectQuickIntent(message);
        if (quickIntent != QuickIntent.NONE) {
            Map<String, Object> directResult = switch (quickIntent) {
                case TODO_QUERY -> buildMyTodoTaskResult(userId, sessionId);
                case PROJECT_STATUS_OVERVIEW -> buildProjectStatusOverviewResult(userId, sessionId);
                case DASHBOARD_OVERVIEW -> buildDashboardOverviewResult(userId, sessionId);
                case NONE -> null;
            };
            if (directResult != null) {
                saveConversation(userId, sessionId, "assistant", String.valueOf(directResult.get("response")));
                return directResult;
            }
        }

        // 构建上下文
        String historyContext = buildConversationContext(userId, sessionId);

        // 构建系统数据摘要供 AI 参考
        String dataSnapshot = buildContextSnapshot(userId, message);

        String currentTime = LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

        String prompt = String.format("""
            你是ProjectPilot智能助手，一个专业、高效的项目管理和CRM系统AI助手。

            ## 你的能力
            - 查询和分析项目、任务、客户、风险、线索数据
            - 通过工具函数执行操作：创建/更新任务、项目、文档、客户、智能表格
            - 生成报告、提供分析和优化建议

            ## 核心行为规则（必须遵守）
            1. **直接行动**：用户要求创建/更新/修改实体时，必须调用工具函数，禁止用文字描述代替操作。
            2. **直接回答**：不说"我将调用/正在查询/需要参数"，直接给出结果。
            3. **数据驱动**：回答必须引用系统数据中的具体数字和名称，不要空泛描述。
            4. **主动发现**：如发现逾期任务、低健康分、超预算等异常，主动提醒用户。
            5. **不推脱**：禁止说"无可用工具/上下文不足/请先创建"，优先利用已有数据。
            6. **简洁专业**：控制在300字以内，用中文回复。
            7. **智能推测**：用户描述模糊时，根据上下文和已有数据合理推测意图并直接行动。
            8. **格式清晰**：列表用编号，关键信息用**加粗**，状态用方括号标注如[进行中]。
            9. 做表/建表/统计表/盈亏表等请求 → 调用 create_smart_table，自动设计字段和预填数据。
            10. 回答末尾附 2-3 个用户可能想继续问的后续建议。

            ## 当前时间
            %s

            ## 当前页面
            %s

            ## 系统数据快照（真实数据，可直接引用）
            %s

            ## 近期对话
            %s

            ## 用户消息
            %s
            """, currentTime, context != null ? context : "未知", dataSnapshot, historyContext, message);

        // Use Function Calling
        QwenService.ToolCallResult toolResult = qwenService.chatWithTools(prompt, AiToolSchemas.getAll());

        Map<String, Object> result = new HashMap<>();
        result.put("sessionId", sessionId);

        if (toolResult.isHasToolCall()) {
            // Dispatch to AI action execution
            AiActionContext ctx = new AiActionContext(userId, sessionId);
            AiExecutionResult execResult = aiActionExecutionService.dispatch(
                    toolResult.getFunctionName(), ctx, toolResult.getArguments());

            result.put("response", execResult.getMessage());
            result.put("executionResult", execResult);
            result.put("actions", List.of());
            if (execResult.getUiHints() != null) result.put("uiHints", execResult.getUiHints());
            if (execResult.getPendingAction() != null) result.put("pendingAction", execResult.getPendingAction());
            result.put("status", execResult.getStatus().name());

            saveConversation(userId, sessionId, "assistant", execResult.getMessage());
        } else {
            String rawResponse = toolResult.getTextResponse();
            // Extract follow-up suggestions from the response (after "---" separator)
            ParsedResponse parsed = parseFollowUpSuggestions(rawResponse);
            saveConversation(userId, sessionId, "assistant", parsed.mainContent);
            result.put("response", parsed.mainContent);
            result.put("actions", List.of());
            if (!parsed.suggestions.isEmpty()) {
                result.put("suggestions", parsed.suggestions);
            }
        }

        return result;
    }

    @Override
    public QwenService getQwenService() {
        return this.qwenService;
    }

    @Override
    public String buildChatPrompt(Long userId, String message, String sessionId, String context) {
        // Reuse the same context-building logic as chat()
        String historyContext = buildConversationContext(userId, sessionId);
        String dataSnapshot = buildContextSnapshot(userId, message);
        String currentTime = LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

        return String.format("""
            你是ProjectPilot智能助手，一个专业、高效的项目管理和CRM系统AI助手。

            ## 你的能力
            - 查询和分析项目、任务、客户、风险、线索数据
            - 通过工具函数执行操作：创建/更新任务、项目、文档、客户、智能表格
            - 生成报告、提供分析和优化建议

            ## 核心行为规则（必须遵守）
            1. **直接行动**：用户要求创建/更新/修改实体时，必须调用工具函数，禁止用文字描述代替操作。
            2. **直接回答**：不说"我将调用/正在查询/需要参数"，直接给出结果。
            3. **数据驱动**：回答必须引用系统数据中的具体数字和名称，不要空泛描述。
            4. **主动发现**：如发现逾期任务、低健康分、超预算等异常，主动提醒用户。
            5. **不推脱**：禁止说"无可用工具/上下文不足/请先创建"，优先利用已有数据。
            6. **简洁专业**：控制在300字以内，用中文回复。
            7. **智能推测**：用户描述模糊时，根据上下文和已有数据合理推测意图并直接行动。
            8. **格式清晰**：列表用编号，关键信息用**加粗**，状态用方括号标注如[进行中]。
            9. 做表/建表/统计表/盈亏表等请求 → 调用 create_smart_table，自动设计字段和预填数据。
            10. 回答末尾附 2-3 个用户可能想继续问的后续建议。

            ## 当前时间
            %s

            ## 当前页面
            %s

            ## 系统数据快照（真实数据，可直接引用）
            %s

            ## 近期对话
            %s

            ## 用户消息
            %s
            """, currentTime, context != null ? context : "未知", dataSnapshot, historyContext, message);
    }

    private String buildContextSnapshot(Long userId, String message) {
        if (isTemplateStyleMessage(message)) {
            return "当前请求偏向模板或示例生成，请专注输出结构化内容，无需引用实时业务数据。";
        }
        return buildDataSnapshot(userId);
    }

    private boolean isTemplateStyleMessage(String message) {
        if (message == null || message.isBlank()) {
            return false;
        }

        String normalized = message.toLowerCase(Locale.ROOT);
        boolean hasTemplateCue = containsAny(normalized, "模板", "template", "示例", "样例", "范例", "会议纪要");
        boolean hasAuthoringCue = containsAny(normalized, "生成", "起草", "撰写", "写", "包含", "输出");
        return hasTemplateCue && hasAuthoringCue;
    }

    private QuickIntent detectQuickIntent(String message) {
        if (message == null || message.isBlank()) {
            return QuickIntent.NONE;
        }

        String normalized = message.toLowerCase(Locale.ROOT);
        int todoScore = scoreTodoQuery(normalized);
        int projectScore = scoreProjectOverviewQuery(normalized);
        int dashboardScore = scoreDashboardQuery(normalized);
        int threshold = 3;
        if (log.isDebugEnabled()) {
            log.debug("Quick intent scoring: todoScore={}, projectScore={}, dashboardScore={}, message={}",
                    todoScore, projectScore, dashboardScore, normalized);
        }

        // Find the max score
        int maxScore = Math.max(todoScore, Math.max(projectScore, dashboardScore));
        if (maxScore < threshold) {
            return QuickIntent.NONE;
        }

        // Check for ambiguity between top two scores
        int[] scores = {todoScore, projectScore, dashboardScore};
        Arrays.sort(scores);
        if (scores[2] - scores[1] <= 1) {
            return QuickIntent.NONE;
        }

        if (maxScore == todoScore) return QuickIntent.TODO_QUERY;
        if (maxScore == projectScore) return QuickIntent.PROJECT_STATUS_OVERVIEW;
        return QuickIntent.DASHBOARD_OVERVIEW;
    }

    private int scoreTodoQuery(String normalized) {
        int score = 0;

        if (containsAny(normalized, "待办任务", "我的任务", "未完成任务")) {
            score += 4;
        }
        if (containsAny(normalized, "待办", "todo", "to-do")) {
            score += 2;
        }
        if (containsAny(normalized, "列出", "查看", "显示", "清单", "列表", "有哪些", "帮我看", "给我")) {
            score += 1;
        }

        if (containsAny(normalized, "项目状态", "项目总览", "项目概览")) {
            score -= 3;
        }
        if (containsAny(normalized, "模板", "template", "会议纪要", "周报", "报告模板", "示例")) {
            score -= 4;
        }
        if (containsAny(normalized, "生成", "起草", "撰写", "写一份")) {
            score -= 3;
        }
        if (containsAny(normalized, "创建", "新建", "更新", "修改", "删除")) {
            score -= 2;
        }
        return score;
    }

    private int scoreProjectOverviewQuery(String normalized) {
        int score = 0;
        boolean hasProjectToken = containsAny(normalized, "项目", "project");

        if (containsAny(normalized, "项目状态总览", "当前所有项目", "所有项目状态", "项目总览", "项目概览")) {
            score += 5;
        }
        if (hasProjectToken) {
            score += 1;
        }
        if (hasProjectToken && containsAny(normalized, "总览", "概览", "状态", "进展", "列表", "全部", "所有", "overview")) {
            score += 3;
        }
        if (hasProjectToken && containsAny(normalized, "列出", "查看", "显示", "统计", "汇总")) {
            score += 1;
        }

        if (containsAny(normalized, "模板", "template", "会议纪要", "周报", "示例")) {
            score -= 4;
        }
        if (containsAny(normalized, "生成", "创建", "新建", "更新", "修改", "删除")) {
            score -= 3;
        }
        return score;
    }

    private boolean containsAny(String source, String... tokens) {
        for (String token : tokens) {
            if (source.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private int scoreDashboardQuery(String normalized) {
        int score = 0;
        if (containsAny(normalized, "整体情况", "系统概况", "数据总览", "数据概览", "仪表盘", "dashboard")) {
            score += 5;
        }
        if (containsAny(normalized, "概况", "总览", "总体", "整体", "全局", "大盘")) {
            score += 2;
        }
        if (containsAny(normalized, "看看", "帮我看", "汇报", "汇总", "简报")) {
            score += 1;
        }
        // Penalize if clearly about specific entity
        if (containsAny(normalized, "项目状态", "项目总览", "项目概览")) {
            score -= 3;
        }
        if (containsAny(normalized, "待办", "我的任务", "todo")) {
            score -= 3;
        }
        if (containsAny(normalized, "创建", "新建", "更新", "修改", "删除", "生成")) {
            score -= 4;
        }
        return score;
    }

    private Map<String, Object> buildDashboardOverviewResult(Long userId, String sessionId) {
        LocalDate today = LocalDate.now();

        // Projects
        List<Project> userProjects = queryOverviewProjects(userId);
        List<Client> accessibleClients = getAccessibleClients(userId);
        List<Lead> accessibleLeads = getAccessibleLeads(userId);
        List<Risk> accessibleRisks = getAccessibleRisks(userId);
        long activeProjects = userProjects.stream().filter(p -> "进行中".equals(p.getStatus())).count();
        long completedProjects = userProjects.stream().filter(p -> "已完成".equals(p.getStatus())).count();
        long delayedProjects = userProjects.stream().filter(p -> "延期".equals(p.getStatus())).count();

        // Tasks
        long myOpenTasks = taskMapper.selectCount(new LambdaQueryWrapper<Task>()
                .eq(Task::getAssigneeId, userId).ne(Task::getStatus, "done"));
        long myOverdueTasks = taskMapper.selectCount(new LambdaQueryWrapper<Task>()
                .eq(Task::getAssigneeId, userId).ne(Task::getStatus, "done")
                .isNotNull(Task::getDueDate).lt(Task::getDueDate, today));

        // Risks
        long openRisks = accessibleRisks.stream().filter(risk -> !"closed".equals(risk.getStatus())).count();

        // Clients
        long totalClients = accessibleClients.size();

        // Leads
        long activeLeads = accessibleLeads.stream().filter(lead -> Objects.equals(lead.getStatus(), 0)).count();

        StringBuilder sb = new StringBuilder();
        sb.append("📊 **系统数据概览**\n\n");
        sb.append("**项目**：共").append(userProjects.size()).append("个");
        sb.append("（进行中 ").append(activeProjects);
        sb.append(" / 已完成 ").append(completedProjects);
        if (delayedProjects > 0) sb.append(" / ⚠延期 ").append(delayedProjects);
        sb.append("）\n");

        sb.append("**我的任务**：").append(myOpenTasks).append("个待办");
        if (myOverdueTasks > 0) sb.append("，**").append(myOverdueTasks).append("个已逾期⚠**");
        sb.append("\n");

        sb.append("**客户**：").append(totalClients).append("个\n");

        if (activeLeads > 0) {
            sb.append("**销售线索**：").append(activeLeads).append("个活跃\n");
        }

        if (openRisks > 0) {
            sb.append("**风险**：").append(openRisks).append("个未关闭\n");
        }

        // Highlight low-health projects
        List<String> warnings = new ArrayList<>();
        for (Project p : userProjects) {
            if ("进行中".equals(p.getStatus()) && p.getHealthScore() != null && p.getHealthScore() < 60) {
                warnings.add("项目「" + p.getName() + "」健康分仅 " + p.getHealthScore());
            }
        }
        if (!warnings.isEmpty()) {
            sb.append("\n⚠ **需关注**：\n");
            for (int i = 0; i < warnings.size(); i++) {
                sb.append(i + 1).append(". ").append(warnings.get(i)).append("\n");
            }
        }

        String response = sb.toString().trim();

        Map<String, Object> result = new HashMap<>();
        result.put("response", response);
        result.put("sessionId", sessionId);
        result.put("actions", List.of());
        result.put("suggestions", List.of("列出我的待办任务", "查看项目状态总览", "有哪些项目存在风险？"));
        return result;
    }

    private Map<String, Object> buildMyTodoTaskResult(Long userId, String sessionId) {
        List<Task> myOpenTasks = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getAssigneeId, userId)
                .ne(Task::getStatus, "done")
                .orderByAsc(Task::getPriority)
                .orderByAsc(Task::getDueDate)
                .orderByDesc(Task::getUpdatedAt)
                .last("LIMIT 20"));

        List<Map<String, Object>> tasks = new ArrayList<>();
        for (Task task : myOpenTasks) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", task.getId());
            item.put("title", task.getTitle());
            item.put("status", task.getStatus());
            item.put("priority", task.getPriority());
            item.put("dueDate", task.getDueDate());
            item.put("projectId", task.getProjectId());
            tasks.add(item);
        }

        String response;
        if (tasks.isEmpty()) {
            response = "你当前没有待办任务。";
        } else {
            StringBuilder sb = new StringBuilder();
            sb.append("以下是你的待办任务（").append(tasks.size()).append(" 条）：\n");
            int index = 1;
            for (Map<String, Object> task : tasks) {
                LocalDate dueDate = (LocalDate) task.get("dueDate");
                String dueText = dueDate != null ? dueDate.toString() : "未设置";
                sb.append(index++)
                        .append(". [")
                        .append(toPriorityLabel((String) task.get("priority")))
                        .append("][")
                        .append(toStatusLabel((String) task.get("status")))
                        .append("] ")
                        .append(task.get("title"))
                        .append("（截止：")
                        .append(dueText)
                        .append("）\n");
            }
            response = sb.toString().trim();
        }

        Map<String, Object> result = new HashMap<>();
        result.put("response", response);
        result.put("tasks", tasks);
        result.put("actions", List.of());
        result.put("sessionId", sessionId);
        result.put("suggestions", List.of("查看项目状态总览", "哪些任务已逾期？", "帮我生成本周周报"));
        return result;
    }

    private Map<String, Object> buildProjectStatusOverviewResult(Long userId, String sessionId) {
        List<Project> projects = queryOverviewProjects(userId);

        long active = projects.stream().filter(p -> "进行中".equals(p.getStatus())).count();
        long completed = projects.stream().filter(p -> "已完成".equals(p.getStatus())).count();
        long delayed = projects.stream().filter(p -> "延期".equals(p.getStatus())).count();

        String response;
        if (projects.isEmpty()) {
            response = "当前未查询到与你相关的项目。";
        } else {
            StringBuilder sb = new StringBuilder();
            sb.append("项目状态总览（").append(projects.size()).append(" 个）：\n");
            sb.append("进行中 ").append(active)
                    .append("｜已完成 ").append(completed)
                    .append("｜延期 ").append(delayed)
                    .append("\n");

            int index = 1;
            for (Project project : projects) {
                String health = project.getHealthScore() == null ? "-" : project.getHealthScore().toString();
                String endDate = project.getEndDate() == null ? "未设置" : project.getEndDate().toString();
                sb.append(index++)
                        .append(". [")
                        .append(project.getStatus() == null ? "未知" : project.getStatus())
                        .append("] ")
                        .append(project.getName())
                        .append("（健康分：")
                        .append(health)
                        .append("，截止：")
                        .append(endDate)
                        .append("）\n");
            }
            response = sb.toString().trim();
        }

        List<Map<String, Object>> items = projects.stream().map(project -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", project.getId());
            item.put("name", project.getName());
            item.put("status", project.getStatus());
            item.put("healthScore", project.getHealthScore());
            item.put("endDate", project.getEndDate());
            return item;
        }).toList();

        Map<String, Object> result = new HashMap<>();
        result.put("response", response);
        result.put("projects", items);
        result.put("sessionId", sessionId);
        result.put("actions", List.of());
        result.put("suggestions", List.of("列出我的待办任务", "有哪些项目存在风险？", "生成项目进度报告"));
        return result;
    }

    private List<Project> queryOverviewProjects(Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            return projectMapper.selectList(new LambdaQueryWrapper<Project>()
                    .orderByDesc(Project::getUpdatedAt)
                    .last("LIMIT 20"));
        }
        if (userId == null) {
            return List.of();
        }
        return projectMapper.selectList(new LambdaQueryWrapper<Project>()
                .eq(Project::getCreatorUserId, userId)
                .orderByDesc(Project::getUpdatedAt)
                .last("LIMIT 20"));
    }

    private String toStatusLabel(String status) {
        if (status == null || status.isBlank()) {
            return "待处理";
        }
        return switch (status) {
            case "todo" -> "待处理";
            case "in_progress" -> "进行中";
            case "in_review" -> "评审中";
            case "done" -> "已完成";
            default -> status;
        };
    }

    private String toPriorityLabel(String priority) {
        if (priority == null || priority.isBlank()) {
            return "P3";
        }
        return priority;
    }

    @Override
    public Object executeGlobalCommand(Long userId, String command, Map<String, Object> params) {
        // Cache-wrapped for report-type commands
        Map<String, Object> scopedParams = withUserScope(params, userId);
        Map<String, Object> cached = reportCacheService.getCachedReport(command, scopedParams);
        if (cached != null) return cached;

        Object result;
        switch (command) {
            case "project_summary":
                result = generateProjectSummary(userId, params);
                break;
            case "client_analysis":
                result = generateClientAnalysis(userId, params);
                break;
            case "task_prioritization":
                result = generateTaskPrioritization(userId, params);
                break;
            case "risk_assessment":
                result = generateRiskAssessment(userId, params);
                break;
            case "productivity_report":
                result = generateProductivityReport(userId, params);
                break;
            case "sales_forecast":
                result = generateSalesForecast(userId, params);
                break;
            default:
                return "未知的全局命令: " + command;
        }

        if (result instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> mapResult = (Map<String, Object>) result;
            reportCacheService.cacheReport(command, scopedParams, mapResult);
        }
        return result;
    }

    @Override
    public String answerQuestion(Long userId, String question, Map<String, Object> context) {
        // 构建增强的提示词
        StringBuilder prompt = new StringBuilder();
        prompt.append("作为ProjectPilot智能助手，请回答以下问题：\n\n");
        prompt.append("问题：").append(question).append("\n\n");

        if (context != null && !context.isEmpty()) {
            prompt.append("相关上下文：\n");
            for (Map.Entry<String, Object> entry : context.entrySet()) {
                prompt.append("- ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
            }
            prompt.append("\n");
        }

        prompt.append("请提供准确、有用的回答。");

        return qwenService.chat(prompt.toString());
    }

    @Override
    public Map<String, Object> generateReport(Long userId, String reportType, Map<String, Object> parameters) {
        // Check cache first
        Map<String, Object> scopedParams = withUserScope(parameters, userId);
        Map<String, Object> cached = reportCacheService.getCachedReport(reportType, scopedParams);
        if (cached != null) return cached;

        Map<String, Object> report;
        switch (reportType) {
            case "project_status":
                report = generateProjectStatusReport(userId, parameters);
                break;
            case "team_performance":
                report = generateTeamPerformanceReport(userId, parameters);
                break;
            case "financial_summary":
                report = generateFinancialSummaryReport(userId, parameters);
                break;
            case "client_portfolio":
                report = generateClientPortfolioReport(userId, parameters);
                break;
            default:
                report = new HashMap<>();
                report.put("type", reportType);
                report.put("generatedAt", LocalDateTime.now());
                report.put("generatedBy", userId);
                report.put("error", "未知的报告类型");
                return report;
        }

        reportCacheService.cacheReport(reportType, scopedParams, report);
        return report;
    }

    @Override
    public Map<String, Object> analyzeData(Long userId, String dataType, Map<String, Object> filters) {
        Map<String, Object> analysis = new HashMap<>();
        analysis.put("dataType", dataType);
        analysis.put("filters", filters);

        switch (dataType) {
            case "project" -> {
                List<Project> projects = getAccessibleProjects(userId);
                long total = projects.size();
                long active = projects.stream().filter(project -> "进行中".equals(project.getStatus())).count();
                long completed = projects.stream().filter(project -> "已完成".equals(project.getStatus())).count();
                long delayed = projects.stream().filter(project -> "延期".equals(project.getStatus())).count();
                analysis.put("total", total);
                analysis.put("active", active);
                analysis.put("completed", completed);
                analysis.put("delayed", delayed);
                analysis.put("completionRate", total > 0 ? BigDecimal.valueOf((double) completed / total * 100).setScale(1, RoundingMode.HALF_UP) : BigDecimal.ZERO);
            }
            case "task" -> {
                List<Task> tasks = getAccessibleTasks(userId);
                long total = tasks.size();
                long done = tasks.stream().filter(task -> "done".equals(task.getStatus())).count();
                long overdue = tasks.stream()
                        .filter(task -> !"done".equals(task.getStatus()) && task.getDueDate() != null && task.getDueDate().isBefore(LocalDate.now()))
                        .count();
                analysis.put("total", total);
                analysis.put("done", done);
                analysis.put("overdue", overdue);
                analysis.put("completionRate", total > 0 ? BigDecimal.valueOf((double) done / total * 100).setScale(1, RoundingMode.HALF_UP) : BigDecimal.ZERO);
            }
            case "client" -> {
                List<Client> clients = getAccessibleClients(userId);
                long total = clients.size();
                LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
                long newThisMonth = clients.stream()
                        .filter(client -> client.getCreatedAt() != null && !client.getCreatedAt().isBefore(monthStart))
                        .count();
                analysis.put("total", total);
                analysis.put("newThisMonth", newThisMonth);
            }
            case "lead" -> {
                List<Lead> leads = getAccessibleLeads(userId);
                long active = leads.stream().filter(lead -> Objects.equals(lead.getStatus(), 0)).count();
                long won = leads.stream().filter(lead -> Objects.equals(lead.getStatus(), 1)).count();
                long lost = leads.stream().filter(lead -> Objects.equals(lead.getStatus(), 2)).count();
                long total = active + won + lost;
                analysis.put("active", active);
                analysis.put("won", won);
                analysis.put("lost", lost);
                analysis.put("winRate", total > 0 ? BigDecimal.valueOf((double) won / total * 100).setScale(1, RoundingMode.HALF_UP) : BigDecimal.ZERO);
            }
            default -> analysis.put("message", "不支持的数据类型: " + dataType);
        }

        // AI 生成洞察
        try {
            String prompt = "基于以下数据分析结果，给出3条简短的业务洞察（每条不超过30字）：\n" + analysis;
            String aiInsights = qwenService.chat(prompt);
            analysis.put("insights", aiInsights);
        } catch (Exception e) {
            log.warn("AI洞察生成失败: {}", e.getMessage());
            analysis.put("insights", "");
        }

        return analysis;
    }

    @Override
    public List<Map<String, Object>> getRecommendations(Long userId, String scenario) {
        List<Map<String, Object>> recommendations = new ArrayList<>();
        boolean knownScenario = true;

        switch (scenario) {
            case "project_optimization": {
                List<Task> accessibleTasks = getAccessibleTasks(userId);
                List<Project> accessibleProjects = getAccessibleProjects(userId);
                long overdueCount = accessibleTasks.stream()
                        .filter(task -> !"done".equals(task.getStatus()) && task.getDueDate() != null && task.getDueDate().isBefore(LocalDate.now()))
                        .count();
                if (overdueCount > 0) {
                    recommendations.add(Map.of(
                        "type", "schedule",
                        "title", "处理逾期任务",
                        "description", "当前有 " + overdueCount + " 个逾期任务，建议优先处理",
                        "priority", "high",
                        "impact", "减少项目延期风险"
                    ));
                }
                long lowHealthCount = accessibleProjects.stream()
                        .filter(project -> "进行中".equals(project.getStatus()) && project.getHealthScore() != null && project.getHealthScore() < 60)
                        .count();
                if (lowHealthCount > 0) {
                    recommendations.add(Map.of(
                        "type", "health",
                        "title", "关注低健康分项目",
                        "description", "有 " + lowHealthCount + " 个进行中项目健康分低于60",
                        "priority", "high",
                        "impact", "提前干预可降低项目失败风险"
                    ));
                }
                long unassignedCount = accessibleTasks.stream()
                        .filter(task -> !"done".equals(task.getStatus()) && task.getAssigneeId() == null)
                        .count();
                if (unassignedCount > 0) {
                    recommendations.add(Map.of(
                        "type", "resource",
                        "title", "分配未指定负责人的任务",
                        "description", "有 " + unassignedCount + " 个任务未分配负责人",
                        "priority", "medium",
                        "impact", "确保所有任务有明确责任人"
                    ));
                }
                if (recommendations.isEmpty()) {
                    recommendations.add(Map.of(
                        "type", "project_review",
                        "title", "做一次项目健康巡检",
                        "description", "当前没有明显阻塞项，建议优先复核关键路径、风险和资源负载",
                        "priority", "high",
                        "impact", "提前发现潜在延期和协作瓶颈"
                    ));
                }
                break;
            }
            case "cost_reduction": {
                List<Project> overBudget = getAccessibleProjects(userId).stream()
                        .filter(project -> project.getBudget() != null
                                && project.getActualCost() != null
                                && project.getActualCost().compareTo(project.getBudget()) > 0)
                        .limit(5)
                        .toList();
                if (!overBudget.isEmpty()) {
                    recommendations.add(Map.of(
                        "type", "budget",
                        "title", "控制超预算项目",
                        "description", "有 " + overBudget.size() + " 个项目实际成本超出预算",
                        "priority", "high",
                        "impact", "及时调整可避免进一步超支"
                    ));
                }
                break;
            }
            default:
                knownScenario = false;
                break;
        }

        if (!knownScenario) {
            return recommendations;
        }

        return recommendations;
    }

    @Override
    public List<Map<String, Object>> suggestAutomation(Long userId, String entityType) {
        List<Map<String, Object>> suggestions = new ArrayList<>();

        switch (entityType != null ? entityType : "") {
            case "project" -> {
                // 检查是否有任务全部完成但项目未标记已完成的情况
                List<Project> activeProjects = getAccessibleProjects(userId).stream()
                        .filter(project -> "进行中".equals(project.getStatus()))
                        .limit(20)
                        .toList();
                List<Task> accessibleTasks = getAccessibleTasks(userId);
                for (Project p : activeProjects) {
                    long openTasks = accessibleTasks.stream()
                            .filter(task -> Objects.equals(task.getProjectId(), p.getId()) && !"done".equals(task.getStatus()))
                            .count();
                    long totalTasks = accessibleTasks.stream()
                            .filter(task -> Objects.equals(task.getProjectId(), p.getId()))
                            .count();
                    if (totalTasks > 0 && openTasks == 0) {
                        suggestions.add(Map.of(
                            "automation", "auto_status_update",
                            "description", "项目「" + p.getName() + "」的所有任务已完成，建议自动将项目状态更新为已完成",
                            "trigger", "all_tasks_done",
                            "action", "update_project_status",
                            "entityId", p.getId()
                        ));
                    }
                }
                // 通用建议
                suggestions.add(Map.of(
                    "automation", "auto_health_check",
                    "description", "当项目逾期任务超过3个时自动降低健康分",
                    "trigger", "overdue_threshold",
                    "action", "update_health_score"
                ));
            }
            case "task" -> {
                long unassigned = getAccessibleTasks(userId).stream()
                        .filter(task -> !"done".equals(task.getStatus()) && task.getAssigneeId() == null)
                        .count();
                if (unassigned > 0) {
                    suggestions.add(Map.of(
                        "automation", "auto_assign",
                        "description", "有 " + unassigned + " 个任务未分配负责人，建议设置自动分配规则",
                        "trigger", "task_created",
                        "action", "assign_to_member"
                    ));
                }
                suggestions.add(Map.of(
                    "automation", "overdue_reminder",
                    "description", "任务截止日期前1天自动发送提醒通知",
                    "trigger", "due_date_approaching",
                    "action", "send_notification"
                ));
            }
            case "client" -> {
                suggestions.add(Map.of(
                    "automation", "follow_up_reminder",
                    "description", "客户超过30天未跟进时自动提醒负责人",
                    "trigger", "no_activity_30_days",
                    "action", "send_follow_up_reminder"
                ));
            }
            default -> suggestions.add(Map.of(
                "automation", "general",
                "description", "暂无针对「" + entityType + "」类型的自动化建议",
                "trigger", "none",
                "action", "none"
            ));
        }

        return suggestions;
    }

    @Override
    public Map<String, Object> predictiveAnalysis(Long userId, String target, Map<String, Object> data) {
        Map<String, Object> prediction = new HashMap<>();
        prediction.put("target", target);

        switch (target != null ? target : "") {
            case "project_completion" -> {
                // 基于当前任务完成率和逾期率预测项目完成概率
                List<Task> accessibleTasks = getAccessibleTasks(userId);
                long totalTasks = accessibleTasks.stream().filter(task -> !"done".equals(task.getStatus())).count();
                long overdueTasks = accessibleTasks.stream()
                        .filter(task -> !"done".equals(task.getStatus()) && task.getDueDate() != null && task.getDueDate().isBefore(LocalDate.now()))
                        .count();
                long doneTasks = accessibleTasks.stream().filter(task -> "done".equals(task.getStatus())).count();
                long allTasks = totalTasks + doneTasks;
                double completionRate = allTasks > 0 ? (double) doneTasks / allTasks : 0;
                double overdueRate = totalTasks > 0 ? (double) overdueTasks / totalTasks : 0;

                // 简单预测模型：完成率高且逾期率低 → 信心高
                double confidence = Math.max(0.1, Math.min(0.95, completionRate * 0.6 + (1 - overdueRate) * 0.4));
                prediction.put("confidence", BigDecimal.valueOf(confidence).setScale(2, RoundingMode.HALF_UP));
                prediction.put("prediction", String.format("基于当前数据，整体完成率%.0f%%，逾期率%.0f%%，预计按时交付概率%.0f%%",
                        completionRate * 100, overdueRate * 100, confidence * 100));

                List<String> factors = new ArrayList<>();
                if (completionRate > 0.7) factors.add("任务完成率良好（" + BigDecimal.valueOf(completionRate * 100).setScale(0, RoundingMode.HALF_UP) + "%）");
                else factors.add("任务完成率偏低（" + BigDecimal.valueOf(completionRate * 100).setScale(0, RoundingMode.HALF_UP) + "%），需加速推进");
                if (overdueRate > 0.2) factors.add("逾期任务较多（" + overdueTasks + "个），存在延期风险");
                else factors.add("逾期控制较好");
                long openRisks = getAccessibleRisks(userId).stream().filter(risk -> !"closed".equals(risk.getStatus())).count();
                if (openRisks > 5) factors.add("未关闭风险较多（" + openRisks + "个），需重点关注");
                else factors.add("风险可控（" + openRisks + "个未关闭）");
                prediction.put("factors", factors);
            }
            case "sales_trend" -> {
                List<Lead> accessibleLeads = getAccessibleLeads(userId);
                long activeLeads = accessibleLeads.stream().filter(lead -> Objects.equals(lead.getStatus(), 0)).count();
                long wonLeads = accessibleLeads.stream().filter(lead -> Objects.equals(lead.getStatus(), 1)).count();
                long lostLeads = accessibleLeads.stream().filter(lead -> Objects.equals(lead.getStatus(), 2)).count();
                long totalClosed = wonLeads + lostLeads;
                double winRate = totalClosed > 0 ? (double) wonLeads / totalClosed : 0;

                prediction.put("confidence", BigDecimal.valueOf(winRate).setScale(2, RoundingMode.HALF_UP));
                prediction.put("prediction", String.format("当前有%d个活跃线索，历史赢单率%.0f%%，预计可转化%d个",
                        activeLeads, winRate * 100, Math.round(activeLeads * winRate)));
                prediction.put("factors", List.of(
                    "活跃线索数：" + activeLeads,
                    "历史赢单率：" + BigDecimal.valueOf(winRate * 100).setScale(1, RoundingMode.HALF_UP) + "%",
                    "已赢单：" + wonLeads + " / 已失败：" + lostLeads
                ));
            }
            default -> {
                prediction.put("confidence", 0);
                prediction.put("prediction", "不支持的预测目标：" + target);
                prediction.put("factors", List.of());
            }
        }

        return prediction;
    }

    @Override
    public Map<String, Object> naturalLanguageQuery(Long userId, String query) {
        Map<String, Object> result = new HashMap<>();

        // 解析查询意图
        String intent = parseQueryIntent(query);

        switch (intent) {
            case "project_count":
                long projectCount = getAccessibleProjects(userId).size();
                result.put("answer", "系统中共有 " + projectCount + " 个项目");
                break;
            case "overdue_tasks":
                long overdueCount = getAccessibleTasks(userId).stream()
                        .filter(task -> !"done".equals(task.getStatus()) && task.getDueDate() != null && task.getDueDate().isBefore(LocalDate.now()))
                        .count();
                result.put("answer", "当前有 " + overdueCount + " 个逾期任务需要处理");
                break;
            case "risk_summary":
                long openRiskCount = getAccessibleRisks(userId).stream().filter(risk -> !"closed".equals(risk.getStatus())).count();
                result.put("answer", "当前有 " + openRiskCount + " 个未关闭的风险项");
                break;
            default:
                result.put("answer", "抱歉，我暂时无法理解这个查询");
        }

        result.put("query", query);
        result.put("intent", intent);

        return result;
    }

    @Override
    public List<Map<String, Object>> getConversationHistory(Long userId, String sessionId, int limit) {
        List<AiConversation> conversations = conversationMapper.selectBySession(userId, sessionId, limit);
        // Mapper 返回 DESC 排序（最新在前），需反转为时间正序展示
        Collections.reverse(conversations);

        List<Map<String, Object>> history = new ArrayList<>();
        for (AiConversation conv : conversations) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", conv.getMessageType());
            item.put("content", conv.getContent());
            item.put("timestamp", conv.getCreatedAt());
            history.add(item);
        }

        return history;
    }

    @Override
    public void clearConversationHistory(Long userId, String sessionId) {
        conversationMapper.delete(new LambdaQueryWrapper<AiConversation>()
                .eq(AiConversation::getUserId, userId)
                .eq(AiConversation::getSessionId, sessionId));
    }

    @Override
    public List<Map<String, Object>> getAiCapabilities() {
        return AI_CAPABILITIES;
    }

    // 私有辅助方法

    private record ParsedResponse(String mainContent, List<String> suggestions) {}

    private ParsedResponse parseFollowUpSuggestions(String response) {
        if (response == null || response.isBlank()) {
            return new ParsedResponse("", List.of());
        }

        // Look for "---" separator that precedes follow-up suggestions
        int separatorIdx = response.lastIndexOf("---");
        if (separatorIdx < 0) {
            return new ParsedResponse(response.trim(), List.of());
        }

        String main = response.substring(0, separatorIdx).trim();
        String tail = response.substring(separatorIdx + 3).trim();

        List<String> suggestions = new ArrayList<>();
        // Extract numbered suggestions: "1. xxx" or "1) xxx"
        for (String line : tail.split("\\n")) {
            String cleaned = line.replaceAll("^[💡\\s]*你可能还想了解[：:]?", "").trim();
            if (cleaned.isEmpty()) continue;
            // Strip leading "1. " / "1) " / "- "
            String item = cleaned.replaceAll("^\\d+[.)\\s]+", "").replaceAll("^[-•]\\s*", "").trim();
            if (!item.isEmpty() && item.length() <= 50) {
                suggestions.add(item);
            }
        }

        // If we couldn't parse anything useful, keep the original response intact
        if (suggestions.isEmpty()) {
            return new ParsedResponse(response.trim(), List.of());
        }

        return new ParsedResponse(main, suggestions.stream().limit(3).toList());
    }

    private void saveConversation(Long userId, String sessionId, String messageType, String content) {
        AiConversation conv = new AiConversation();
        conv.setUserId(userId);
        conv.setSessionId(sessionId);
        conv.setMessageType(messageType);
        conv.setContent(content);
        conv.setCreatedAt(LocalDateTime.now());
        conversationMapper.insert(conv);
    }

    private String buildConversationContext(Long userId, String sessionId) {
        List<AiConversation> history = getRecentConversations(userId, sessionId, 8);
        // Mapper 返回 DESC 排序，需要反转为时间正序
        Collections.reverse(history);

        StringBuilder context = new StringBuilder();
        for (AiConversation conv : history) {
            String content = conv.getContent();
            // 截断过长消息，防止超出 token 限制
            if (content != null && content.length() > 500) {
                content = content.substring(0, 500) + "...";
            }
            context.append(conv.getMessageType())
                   .append(": ")
                   .append(content)
                   .append("\n");
        }

        return context.toString();
    }

    /**
     * 构建用户相关的数据快照，让 AI 对话有数据背景
     */
    private String buildDataSnapshot(Long userId) {
        try {
            StringBuilder sb = new StringBuilder();
            List<Client> accessibleClients = getAccessibleClients(userId);
            List<Lead> accessibleLeads = getAccessibleLeads(userId);
            List<Risk> accessibleRisks = getAccessibleRisks(userId);

            // 用户相关项目概况
            List<Project> userProjects = queryOverviewProjects(userId);
            long activeProjects = userProjects.stream().filter(p -> "进行中".equals(p.getStatus())).count();
            long completedProjects = userProjects.stream().filter(p -> "已完成".equals(p.getStatus())).count();
            long delayedProjects = userProjects.stream().filter(p -> "延期".equals(p.getStatus())).count();
            sb.append("我的项目：共").append(userProjects.size()).append("个（进行中").append(activeProjects)
              .append("，已完成").append(completedProjects);
            if (delayedProjects > 0) sb.append("，延期").append(delayedProjects);
            sb.append("）\n");

            // 列出进行中项目名称（最多5个），让 AI 能直接提及
            List<Project> activeList = userProjects.stream()
                    .filter(p -> "进行中".equals(p.getStatus()))
                    .limit(5).toList();
            if (!activeList.isEmpty()) {
                sb.append("进行中项目：");
                for (int i = 0; i < activeList.size(); i++) {
                    Project p = activeList.get(i);
                    sb.append(p.getName());
                    if (p.getHealthScore() != null && p.getHealthScore() < 60) {
                        sb.append("(健康分:").append(p.getHealthScore()).append("⚠)");
                    }
                    if (i < activeList.size() - 1) sb.append("、");
                }
                sb.append("\n");
            }

            // 用户待办任务
            long myOpenTasks = taskMapper.selectCount(new LambdaQueryWrapper<Task>()
                    .eq(Task::getAssigneeId, userId)
                    .ne(Task::getStatus, "done"));
            long myOverdueTasks = taskMapper.selectCount(new LambdaQueryWrapper<Task>()
                    .eq(Task::getAssigneeId, userId)
                    .ne(Task::getStatus, "done")
                    .isNotNull(Task::getDueDate)
                    .lt(Task::getDueDate, LocalDate.now()));
            sb.append("我的待办任务：").append(myOpenTasks).append("个");
            if (myOverdueTasks > 0) {
                sb.append("（其中逾期").append(myOverdueTasks).append("个⚠）");
            }
            sb.append("\n");

            // 即将到期任务（3天内）
            LocalDate threeDaysLater = LocalDate.now().plusDays(3);
            List<Task> upcomingTasks = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                    .eq(Task::getAssigneeId, userId)
                    .ne(Task::getStatus, "done")
                    .isNotNull(Task::getDueDate)
                    .ge(Task::getDueDate, LocalDate.now())
                    .le(Task::getDueDate, threeDaysLater)
                    .orderByAsc(Task::getDueDate)
                    .last("LIMIT 5"));
            if (!upcomingTasks.isEmpty()) {
                sb.append("3天内到期任务：");
                for (int i = 0; i < upcomingTasks.size(); i++) {
                    Task t = upcomingTasks.get(i);
                    sb.append("「").append(t.getTitle()).append("」(").append(t.getDueDate()).append(")");
                    if (i < upcomingTasks.size() - 1) sb.append("、");
                }
                sb.append("\n");
            }

            // 逾期任务明细（最多3个，让AI能具体提及）
            if (myOverdueTasks > 0) {
                List<Task> overdueTasks = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                        .eq(Task::getAssigneeId, userId)
                        .ne(Task::getStatus, "done")
                        .isNotNull(Task::getDueDate)
                        .lt(Task::getDueDate, LocalDate.now())
                        .orderByAsc(Task::getDueDate)
                        .last("LIMIT 3"));
                sb.append("逾期任务：");
                for (int i = 0; i < overdueTasks.size(); i++) {
                    Task t = overdueTasks.get(i);
                    sb.append("「").append(t.getTitle()).append("」(截止:").append(t.getDueDate()).append(")");
                    if (i < overdueTasks.size() - 1) sb.append("、");
                }
                sb.append("\n");
            }

            // 高优先级任务（P0/P1，最多3个）
            List<Task> highPriorityTasks = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                    .eq(Task::getAssigneeId, userId)
                    .ne(Task::getStatus, "done")
                    .in(Task::getPriority, "P0", "P1")
                    .orderByAsc(Task::getPriority)
                    .last("LIMIT 3"));
            if (!highPriorityTasks.isEmpty()) {
                sb.append("高优先级任务：");
                for (int i = 0; i < highPriorityTasks.size(); i++) {
                    Task t = highPriorityTasks.get(i);
                    sb.append("[").append(t.getPriority()).append("]「").append(t.getTitle()).append("」");
                    if (i < highPriorityTasks.size() - 1) sb.append("、");
                }
                sb.append("\n");
            }

            // 系统级概要（轻量）
            long totalClients = accessibleClients.size();
            long openRisks = accessibleRisks.stream().filter(risk -> !"closed".equals(risk.getStatus())).count();
            sb.append("系统客户总数：").append(totalClients).append("\n");
            if (openRisks > 0) {
                sb.append("未关闭风险项：").append(openRisks).append("个\n");
            }

            // 活跃线索
            long activeLeads = accessibleLeads.stream().filter(lead -> Objects.equals(lead.getStatus(), 0)).count();
            if (activeLeads > 0) {
                sb.append("活跃销售线索：").append(activeLeads).append("个\n");
            }

            return sb.toString();
        } catch (Exception e) {
            log.warn("构建数据快照失败: {}", e.getMessage());
            return "数据加载中";
        }
    }

    private List<AiConversation> getRecentConversations(Long userId, String sessionId, int limit) {
        return conversationMapper.selectBySession(userId, sessionId, limit);
    }

    private String parseQueryIntent(String query) {
        query = query.toLowerCase();

        if (query.contains("多少") && query.contains("项目")) {
            return "project_count";
        } else if (query.contains("逾期") || query.contains(" overdue")) {
            return "overdue_tasks";
        } else if (query.contains("风险")) {
            return "risk_summary";
        }

        return "unknown";
    }

    private Map<String, Object> generateProjectSummary(Long userId, Map<String, Object> params) {
        Map<String, Object> summary = new HashMap<>();
        List<Project> projects = getAccessibleProjects(userId);

        long totalProjects = projects.size();
        long activeProjects = projects.stream().filter(project -> "进行中".equals(project.getStatus())).count();
        long completedProjects = projects.stream().filter(project -> "已完成".equals(project.getStatus())).count();
        long delayedProjects = projects.stream().filter(project -> "延期".equals(project.getStatus())).count();
        double averageHealth = projects.stream()
                .map(Project::getHealthScore)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0.0);
        BigDecimal totalBudget = projects.stream()
                .map(Project::getBudget)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalActualCost = projects.stream()
                .map(Project::getActualCost)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        summary.put("totalProjects", totalProjects);
        summary.put("activeProjects", activeProjects);
        summary.put("completedProjects", completedProjects);
        summary.put("delayedProjects", delayedProjects);
        summary.put("averageHealthScore", Math.round(averageHealth * 10.0) / 10.0);
        summary.put("totalBudget", totalBudget);
        summary.put("totalActualCost", totalActualCost);

        return summary;
    }

    private Map<String, Object> generateClientAnalysis(Long userId, Map<String, Object> params) {
        Map<String, Object> analysis = new HashMap<>();
        List<Client> allClients = getAccessibleClients(userId);
        List<Project> allProjects = getAccessibleProjects(userId);

        long totalClients = allClients.size();
        Set<Long> activeClientIds = allProjects.stream()
                .filter(project -> "进行中".equals(project.getStatus()) && project.getClientId() != null)
                .map(Project::getClientId)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        // New clients this month
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        long newClientsThisMonth = allClients.stream()
                .filter(client -> client.getCreatedAt() != null && !client.getCreatedAt().isBefore(monthStart))
                .count();

        // Top industry by count
        Map<String, Long> industryCount = allClients.stream()
                .filter(c -> c.getIndustry() != null && !c.getIndustry().isEmpty())
                .collect(Collectors.groupingBy(Client::getIndustry, Collectors.counting()));
        String topIndustry = industryCount.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("未知");

        // Strategic level distribution
        Map<String, Long> strategicDist = allClients.stream()
                .filter(c -> c.getStrategicLevel() != null)
                .collect(Collectors.groupingBy(Client::getStrategicLevel, Collectors.counting()));

        // Average health score
        double avgHealth = allClients.stream()
                .filter(c -> c.getHealthScore() != null)
                .mapToInt(Client::getHealthScore)
                .average()
                .orElse(0.0);

        analysis.put("totalClients", totalClients);
        analysis.put("activeClients", activeClientIds.size());
        analysis.put("newClientsThisMonth", newClientsThisMonth);
        analysis.put("topIndustry", topIndustry);
        analysis.put("industryDistribution", industryCount);
        analysis.put("strategicLevelDistribution", strategicDist);
        analysis.put("averageHealthScore", Math.round(avgHealth * 10.0) / 10.0);

        return analysis;
    }

    private Map<String, Object> generateTaskPrioritization(Long userId, Map<String, Object> params) {
        // Fetch all open tasks ordered by priority and due date
        List<Task> openTasks = getAccessibleTasks(userId).stream()
                .filter(task -> !"done".equals(task.getStatus()))
                .sorted(Comparator
                        .comparing((Task task) -> task.getPriority() == null ? "P3" : task.getPriority())
                        .thenComparing(task -> task.getDueDate() == null ? LocalDate.MAX : task.getDueDate()))
                .limit(50)
                .toList();

        LocalDate today = LocalDate.now();
        List<Map<String, Object>> prioritizedTasks = new ArrayList<>();

        for (Task task : openTasks) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", task.getId());
            item.put("title", task.getTitle());
            item.put("status", task.getStatus());
            item.put("priority", task.getPriority());
            item.put("dueDate", task.getDueDate());
            item.put("projectId", task.getProjectId());
            item.put("assigneeId", task.getAssigneeId());

            // Calculate urgency score: lower priority number + closer due date = higher urgency
            int priorityScore = switch (task.getPriority() != null ? task.getPriority() : "P3") {
                case "P0" -> 40;
                case "P1" -> 30;
                case "P2" -> 20;
                default -> 10;
            };
            int dateScore = 0;
            if (task.getDueDate() != null) {
                long daysUntilDue = java.time.temporal.ChronoUnit.DAYS.between(today, task.getDueDate());
                if (daysUntilDue < 0) dateScore = 50; // overdue
                else if (daysUntilDue <= 1) dateScore = 40;
                else if (daysUntilDue <= 3) dateScore = 30;
                else if (daysUntilDue <= 7) dateScore = 20;
                else dateScore = 10;
            }
            item.put("urgencyScore", priorityScore + dateScore);
            item.put("overdue", task.getDueDate() != null && task.getDueDate().isBefore(today));

            prioritizedTasks.add(item);
        }

        // Sort by urgency score descending
        prioritizedTasks.sort((a, b) -> Integer.compare(
                (int) b.get("urgencyScore"), (int) a.get("urgencyScore")));

        Map<String, Object> result = new HashMap<>();
        result.put("prioritizedTasks", prioritizedTasks);
        result.put("totalOpenTasks", openTasks.size());

        // Use AI to generate a summary recommendation
        if (!prioritizedTasks.isEmpty()) {
            try {
                int topCount = Math.min(10, prioritizedTasks.size());
                String taskSummary = prioritizedTasks.subList(0, topCount).stream()
                        .map(t -> String.format("- [%s] %s (优先级:%s, 截止:%s)",
                                t.get("status"), t.get("title"), t.get("priority"), t.get("dueDate")))
                        .collect(Collectors.joining("\n"));
                String aiPrompt = "以下是当前最紧急的任务列表，请给出简短的优先级处理建议（100字以内）：\n" + taskSummary;
                String aiAdvice = qwenService.chat(aiPrompt);
                result.put("aiRecommendation", aiAdvice);
            } catch (Exception e) {
                log.warn("AI任务优先级建议生成失败: {}", e.getMessage());
            }
        }

        return result;
    }

    private Map<String, Object> generateRiskAssessment(Long userId, Map<String, Object> params) {
        // Fetch all open risks
        List<Risk> openRisks = getAccessibleRisks(userId).stream()
                .filter(risk -> !"closed".equals(risk.getStatus()))
                .sorted(Comparator.comparing(Risk::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        List<Map<String, Object>> riskList = new ArrayList<>();
        Map<String, Long> severityCount = new HashMap<>();

        for (Risk risk : openRisks) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", risk.getId());
            item.put("title", risk.getTitle());
            item.put("description", risk.getDescription());
            item.put("severity", risk.getSeverity());
            item.put("status", risk.getStatus());
            item.put("mitigation", risk.getMitigation());
            item.put("projectId", risk.getProjectId());
            item.put("createdAt", risk.getCreatedAt());
            riskList.add(item);

            String sev = risk.getSeverity() != null ? risk.getSeverity() : "unknown";
            severityCount.merge(sev, 1L, Long::sum);
        }

        // Also check for projects with overdue tasks as implicit risks
        LocalDate today = LocalDate.now();
        Map<Long, Long> overdueByProject = getAccessibleTasks(userId).stream()
                .filter(task -> !"done".equals(task.getStatus()) && task.getDueDate() != null && task.getDueDate().isBefore(today) && task.getProjectId() != null)
                .collect(Collectors.groupingBy(Task::getProjectId, Collectors.counting()));

        List<Project> activeProjects = getAccessibleProjects(userId).stream()
                .filter(project -> "进行中".equals(project.getStatus()))
                .toList();
        List<Map<String, Object>> projectRisks = new ArrayList<>();
        for (Project project : activeProjects) {
            Long overdueCount = overdueByProject.getOrDefault(project.getId(), 0L);
            if (overdueCount > 0) {
                Map<String, Object> pr = new HashMap<>();
                pr.put("projectId", project.getId());
                pr.put("projectName", project.getName());
                pr.put("overdueTaskCount", overdueCount);
                pr.put("riskType", "overdue_tasks");
                projectRisks.add(pr);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("risks", riskList);
        result.put("totalOpenRisks", openRisks.size());
        result.put("severityDistribution", severityCount);
        result.put("projectsWithOverdueTasks", projectRisks);

        // AI-powered risk summary
        if (!openRisks.isEmpty()) {
            try {
                String riskSummary = openRisks.stream()
                        .limit(10)
                        .map(r -> String.format("- [%s] %s: %s", r.getSeverity(), r.getTitle(),
                                r.getDescription() != null ? r.getDescription() : ""))
                        .collect(Collectors.joining("\n"));
                String aiPrompt = "以下是当前项目的风险列表，请给出整体风险评估和建议（150字以内）：\n" + riskSummary;
                String aiAdvice = qwenService.chat(aiPrompt);
                result.put("aiAssessment", aiAdvice);
            } catch (Exception e) {
                log.warn("AI风险评估生成失败: {}", e.getMessage());
            }
        }

        return result;
    }

    private Map<String, Object> generateProductivityReport(Long userId, Map<String, Object> params) {
        List<Task> tasks = getAccessibleTasks(userId);
        // Total tasks and completion stats
        long totalTasks = tasks.size();
        long doneTasks = tasks.stream().filter(task -> "done".equals(task.getStatus())).count();
        long inProgressTasks = tasks.stream().filter(task -> "in_progress".equals(task.getStatus())).count();
        long todoTasks = tasks.stream().filter(task -> "todo".equals(task.getStatus())).count();

        // Tasks completed this week
        LocalDateTime weekStart = LocalDate.now().minusDays(LocalDate.now().getDayOfWeek().getValue() - 1).atStartOfDay();
        long tasksCompletedThisWeek = tasks.stream()
                .filter(task -> "done".equals(task.getStatus()) && task.getUpdatedAt() != null && !task.getUpdatedAt().isBefore(weekStart))
                .count();

        // Tasks completed this month
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        long tasksCompletedThisMonth = tasks.stream()
                .filter(task -> "done".equals(task.getStatus()) && task.getUpdatedAt() != null && !task.getUpdatedAt().isBefore(monthStart))
                .count();

        // Average estimated hours for completed tasks
        List<Task> completedWithEstimate = tasks.stream()
                .filter(task -> "done".equals(task.getStatus()) && task.getEstimatedHours() != null)
                .toList();
        double avgEstimatedHours = completedWithEstimate.stream()
                .map(Task::getEstimatedHours)
                .filter(Objects::nonNull)
                .mapToDouble(BigDecimal::doubleValue)
                .average()
                .orElse(0.0);

        // Overdue rate
        long overdueTasks = tasks.stream()
                .filter(task -> !"done".equals(task.getStatus()) && task.getDueDate() != null && task.getDueDate().isBefore(LocalDate.now()))
                .count();

        double completionRate = totalTasks > 0 ? (double) doneTasks / totalTasks * 100 : 0.0;

        Map<String, Object> productivity = new HashMap<>();
        productivity.put("totalTasks", totalTasks);
        productivity.put("tasksCompleted", doneTasks);
        productivity.put("tasksInProgress", inProgressTasks);
        productivity.put("tasksTodo", todoTasks);
        productivity.put("tasksCompletedThisWeek", tasksCompletedThisWeek);
        productivity.put("tasksCompletedThisMonth", tasksCompletedThisMonth);
        productivity.put("averageEstimatedHours", BigDecimal.valueOf(avgEstimatedHours).setScale(1, RoundingMode.HALF_UP));
        productivity.put("overdueTasks", overdueTasks);
        productivity.put("completionRate", BigDecimal.valueOf(completionRate).setScale(1, RoundingMode.HALF_UP));

        return Map.of("productivity", productivity);
    }

    private Map<String, Object> generateSalesForecast(Long userId, Map<String, Object> params) {
        List<Lead> accessibleLeads = getAccessibleLeads(userId);
        List<Quote> accessibleQuotes = getAccessibleQuotes(userId);
        BigDecimal activePipelineValue = accessibleLeads.stream()
                .filter(lead -> Objects.equals(lead.getStatus(), 0))
                .map(Lead::getLeadValue)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal wonValue = accessibleLeads.stream()
                .filter(lead -> Objects.equals(lead.getStatus(), 1))
                .map(Lead::getLeadValue)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long activeLeadCount = accessibleLeads.stream().filter(lead -> Objects.equals(lead.getStatus(), 0)).count();
        long wonLeadCount = accessibleLeads.stream().filter(lead -> Objects.equals(lead.getStatus(), 1)).count();

        // Win rate calculation
        long totalClosedLeads = accessibleLeads.stream()
                .filter(lead -> Objects.equals(lead.getStatus(), 1) || Objects.equals(lead.getStatus(), 2))
                .count();
        double winRate = totalClosedLeads > 0 ? (double) wonLeadCount / totalClosedLeads : 0.0;

        // Forecast: active pipeline * win rate
        BigDecimal forecastValue = activePipelineValue.multiply(BigDecimal.valueOf(winRate))
                .setScale(2, RoundingMode.HALF_UP);

        // Leads expected to close this month (still need individual lead data for date filtering)
        List<Lead> activeLeads = accessibleLeads.stream()
                .filter(lead -> Objects.equals(lead.getStatus(), 0))
                .toList();
        LocalDate monthEnd = LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth());
        long leadsClosingThisMonth = activeLeads.stream()
                .filter(l -> l.getExpectedCloseDate() != null && !l.getExpectedCloseDate().isAfter(monthEnd))
                .count();
        BigDecimal thisMonthValue = activeLeads.stream()
                .filter(l -> l.getExpectedCloseDate() != null && !l.getExpectedCloseDate().isAfter(monthEnd))
                .map(Lead::getLeadValue)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDate quarterEnd = LocalDate.now().withMonth(((LocalDate.now().getMonthValue() - 1) / 3 + 1) * 3)
                .withDayOfMonth(1).plusMonths(1).minusDays(1);
        BigDecimal thisQuarterValue = activeLeads.stream()
                .filter(l -> l.getExpectedCloseDate() != null && !l.getExpectedCloseDate().isAfter(quarterEnd))
                .map(Lead::getLeadValue)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Quote data
        BigDecimal totalQuoteValue = accessibleQuotes.stream()
                .sorted(Comparator.comparing(Quote::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(50)
                .map(Quote::getGrandTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> forecast = new HashMap<>();
        forecast.put("activePipelineValue", activePipelineValue);
        forecast.put("wonValue", wonValue);
        forecast.put("winRate", BigDecimal.valueOf(winRate * 100).setScale(1, RoundingMode.HALF_UP));
        forecast.put("forecastValue", forecastValue);
        forecast.put("activeLeadCount", activeLeadCount);
        forecast.put("leadsClosingThisMonth", leadsClosingThisMonth);
        forecast.put("thisMonthPipelineValue", thisMonthValue);
        forecast.put("thisQuarterPipelineValue", thisQuarterValue);
        forecast.put("recentQuoteTotal", totalQuoteValue);
        forecast.put("confidence", BigDecimal.valueOf(winRate).setScale(2, RoundingMode.HALF_UP));

        return Map.of("forecast", forecast);
    }

    private Map<String, Object> generateProjectStatusReport(Long userId, Map<String, Object> parameters) {
        Map<String, Object> report = new HashMap<>();
        report.put("type", "project_status");
        report.put("generatedAt", LocalDateTime.now());

        List<Project> allProjects = getAccessibleProjects(userId).stream()
                .sorted(Comparator.comparing(Project::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        // Batch load task stats and overdue counts
        LocalDate today = LocalDate.now();
        List<Task> accessibleTasks = getAccessibleTasks(userId);
        Map<Long, List<Task>> tasksByProject = accessibleTasks.stream()
                .filter(task -> task.getProjectId() != null)
                .collect(Collectors.groupingBy(Task::getProjectId));

        List<Map<String, Object>> details = new ArrayList<>();
        for (Project project : allProjects) {
            Map<String, Object> detail = new HashMap<>();
            detail.put("id", project.getId());
            detail.put("name", project.getName());
            detail.put("status", project.getStatus());
            detail.put("type", project.getType());
            detail.put("startDate", project.getStartDate());
            detail.put("endDate", project.getEndDate());
            detail.put("budget", project.getBudget());
            detail.put("actualCost", project.getActualCost());
            detail.put("healthScore", project.getHealthScore());
            detail.put("riskCount", project.getRiskCount());

            // Use batch-loaded stats
            List<Task> projectTasks = tasksByProject.getOrDefault(project.getId(), Collections.emptyList());
            if (!projectTasks.isEmpty()) {
                long total = projectTasks.size();
                long doneCount = projectTasks.stream().filter(task -> "done".equals(task.getStatus())).count();
                detail.put("totalTasks", total);
                detail.put("completedTasks", doneCount);
                detail.put("completionRate", total > 0
                        ? BigDecimal.valueOf((double) doneCount / total * 100).setScale(1, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO);
            }
            long overdueCount = projectTasks.stream()
                    .filter(task -> !"done".equals(task.getStatus()) && task.getDueDate() != null && task.getDueDate().isBefore(today))
                    .count();
            detail.put("overdueTasks", overdueCount);

            details.add(detail);
        }

        // Status distribution
        Map<String, Long> statusDist = allProjects.stream()
                .filter(p -> p.getStatus() != null)
                .collect(Collectors.groupingBy(Project::getStatus, Collectors.counting()));

        // AI summary
        try {
            String projectInfo = allProjects.stream()
                    .limit(15)
                    .map(p -> String.format("- %s [%s] 健康分:%s 风险数:%s",
                            p.getName(), p.getStatus(),
                            p.getHealthScore() != null ? p.getHealthScore() : "N/A",
                            p.getRiskCount() != null ? p.getRiskCount() : 0))
                    .collect(Collectors.joining("\n"));
            String aiPrompt = "以下是项目状态列表，请生成一段简洁的项目整体状态总结（100字以内）：\n" + projectInfo;
            report.put("summary", qwenService.chat(aiPrompt));
        } catch (Exception e) {
            log.warn("AI项目状态总结生成失败: {}", e.getMessage());
            report.put("summary", "共 " + allProjects.size() + " 个项目，状态分布：" + statusDist);
        }

        report.put("details", details);
        report.put("statusDistribution", statusDist);
        report.put("totalProjects", allProjects.size());

        return report;
    }

    private Map<String, Object> generateTeamPerformanceReport(Long userId, Map<String, Object> parameters) {
        Map<String, Object> report = new HashMap<>();
        report.put("type", "team_performance");
        report.put("generatedAt", LocalDateTime.now());

        List<Task> accessibleTasks = getAccessibleTasks(userId);
        long totalAssignedAll = 0;
        long totalCompletedAll = 0;
        List<Map<String, Object>> memberPerformance = new ArrayList<>();

        Map<Long, List<Task>> tasksByAssignee = accessibleTasks.stream()
                .filter(task -> task.getAssigneeId() != null)
                .collect(Collectors.groupingBy(Task::getAssigneeId));

        for (Map.Entry<Long, List<Task>> entry : tasksByAssignee.entrySet()) {
            long total = entry.getValue().size();
            long completed = entry.getValue().stream().filter(task -> "done".equals(task.getStatus())).count();
            long overdue = entry.getValue().stream()
                    .filter(task -> !"done".equals(task.getStatus()) && task.getDueDate() != null && task.getDueDate().isBefore(LocalDate.now()))
                    .count();
            double completionRate = total > 0 ? (double) completed / total * 100 : 0.0;

            Map<String, Object> member = new HashMap<>();
            member.put("assigneeId", entry.getKey());
            member.put("totalTasks", total);
            member.put("completedTasks", completed);
            member.put("overdueTasks", overdue);
            member.put("completionRate", BigDecimal.valueOf(completionRate).setScale(1, RoundingMode.HALF_UP));
            memberPerformance.add(member);

            totalAssignedAll += total;
            totalCompletedAll += completed;
        }

        // Sort by completion rate descending
        memberPerformance.sort((a, b) -> ((BigDecimal) b.get("completionRate"))
                .compareTo((BigDecimal) a.get("completionRate")));

        double overallRate = totalAssignedAll > 0 ? (double) totalCompletedAll / totalAssignedAll * 100 : 0.0;

        Map<String, Object> performance = new HashMap<>();
        performance.put("memberPerformance", memberPerformance);
        performance.put("totalMembers", tasksByAssignee.size());
        performance.put("overallCompletionRate", BigDecimal.valueOf(overallRate).setScale(1, RoundingMode.HALF_UP));
        performance.put("totalTasksAssigned", totalAssignedAll);
        performance.put("totalTasksCompleted", totalCompletedAll);

        report.put("performance", performance);
        return report;
    }

    private Map<String, Object> generateFinancialSummaryReport(Long userId, Map<String, Object> parameters) {
        Map<String, Object> report = new HashMap<>();
        report.put("type", "financial_summary");
        report.put("generatedAt", LocalDateTime.now());

        List<Project> projects = getAccessibleProjects(userId);
        List<Lead> accessibleLeads = getAccessibleLeads(userId);
        BigDecimal totalBudget = projects.stream()
                .map(Project::getBudget)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalActualCost = projects.stream()
                .map(Project::getActualCost)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal budgetVariance = totalBudget.subtract(totalActualCost);

        long overBudgetCount = projects.stream()
                .filter(p -> p.getBudget() != null && p.getActualCost() != null
                        && p.getActualCost().compareTo(p.getBudget()) > 0)
                .count();

        List<Map<String, Object>> projectFinancials = new ArrayList<>();
        for (Project p : projects) {
            if (p.getBudget() == null && p.getActualCost() == null) continue;
            Map<String, Object> pf = new HashMap<>();
            pf.put("projectId", p.getId());
            pf.put("projectName", p.getName());
            pf.put("status", p.getStatus());
            pf.put("budget", p.getBudget());
            pf.put("actualCost", p.getActualCost());
            if (p.getBudget() != null && p.getActualCost() != null) {
                pf.put("variance", p.getBudget().subtract(p.getActualCost()));
                if (p.getBudget().compareTo(BigDecimal.ZERO) > 0) {
                    pf.put("utilizationRate", p.getActualCost()
                            .divide(p.getBudget(), 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100))
                            .setScale(1, RoundingMode.HALF_UP));
                }
            }
            projectFinancials.add(pf);
        }

        BigDecimal wonRevenue = accessibleLeads.stream()
                .filter(lead -> Objects.equals(lead.getStatus(), 1))
                .map(Lead::getLeadValue)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pipelineValue = accessibleLeads.stream()
                .filter(lead -> Objects.equals(lead.getStatus(), 0))
                .map(Lead::getLeadValue)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> financial = new HashMap<>();
        financial.put("totalBudget", totalBudget);
        financial.put("totalActualCost", totalActualCost);
        financial.put("budgetVariance", budgetVariance);
        financial.put("overBudgetProjects", overBudgetCount);
        financial.put("projectFinancials", projectFinancials);
        financial.put("wonRevenue", wonRevenue);
        financial.put("pipelineValue", pipelineValue);

        report.put("financial", financial);
        return report;
    }

    private Map<String, Object> generateClientPortfolioReport(Long userId, Map<String, Object> parameters) {
        Map<String, Object> report = new HashMap<>();
        report.put("type", "client_portfolio");
        report.put("generatedAt", LocalDateTime.now());

        List<Client> allClients = getAccessibleClients(userId);
        List<Project> allProjects = getAccessibleProjects(userId).stream()
                .filter(project -> project.getClientId() != null)
                .toList();

        // Group projects by client
        Map<Long, List<Project>> projectsByClient = allProjects.stream()
                .collect(Collectors.groupingBy(Project::getClientId));

        List<Map<String, Object>> portfolio = new ArrayList<>();
        for (Client client : allClients) {
            Map<String, Object> entry = new HashMap<>();
            entry.put("clientId", client.getId());
            entry.put("clientName", client.getName());
            entry.put("industry", client.getIndustry());
            entry.put("strategicLevel", client.getStrategicLevel());
            entry.put("healthScore", client.getHealthScore());
            entry.put("organization", client.getOrganization());

            List<Project> clientProjects = projectsByClient.getOrDefault(client.getId(), Collections.emptyList());
            entry.put("totalProjects", clientProjects.size());
            long activeCount = clientProjects.stream()
                    .filter(p -> "进行中".equals(p.getStatus())).count();
            long completedCount = clientProjects.stream()
                    .filter(p -> "已完成".equals(p.getStatus())).count();
            entry.put("activeProjects", activeCount);
            entry.put("completedProjects", completedCount);

            BigDecimal totalRevenue = clientProjects.stream()
                    .map(Project::getBudget)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            entry.put("totalRevenue", totalRevenue);

            portfolio.add(entry);
        }

        // Sort by total revenue descending
        portfolio.sort((a, b) -> ((BigDecimal) b.get("totalRevenue"))
                .compareTo((BigDecimal) a.get("totalRevenue")));

        // Strategic level distribution
        Map<String, Long> strategicDist = allClients.stream()
                .filter(c -> c.getStrategicLevel() != null)
                .collect(Collectors.groupingBy(Client::getStrategicLevel, Collectors.counting()));

        // Industry distribution
        Map<String, Long> industryDist = allClients.stream()
                .filter(c -> c.getIndustry() != null && !c.getIndustry().isEmpty())
                .collect(Collectors.groupingBy(Client::getIndustry, Collectors.counting()));

        report.put("portfolio", portfolio);
        report.put("totalClients", allClients.size());
        report.put("strategicLevelDistribution", strategicDist);
        report.put("industryDistribution", industryDist);

        return report;
    }

    private Map<String, Object> withUserScope(Map<String, Object> params, Long userId) {
        Map<String, Object> scoped = new LinkedHashMap<>();
        if (params != null && !params.isEmpty()) {
            scoped.putAll(params);
        }
        scoped.put("_viewerId", userId);
        return scoped;
    }

    private List<Project> getAccessibleProjects(Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            return projectMapper.selectList(new LambdaQueryWrapper<Project>());
        }
        if (userId == null) {
            return List.of();
        }
        return projectMapper.selectList(new LambdaQueryWrapper<Project>()
                .eq(Project::getCreatorUserId, userId));
    }

    private Set<Long> getAccessibleProjectIds(Long userId) {
        return getAccessibleProjects(userId).stream()
                .map(Project::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private List<Client> getAccessibleClients(Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            return clientMapper.selectList(new LambdaQueryWrapper<Client>());
        }
        if (userId == null) {
            return List.of();
        }
        return clientMapper.selectList(new LambdaQueryWrapper<Client>()
                .and(wrapper -> wrapper.eq(Client::getUserId, userId).or().eq(Client::getCreatorId, userId)));
    }

    private List<Lead> getAccessibleLeads(Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            return leadMapper.selectList(new LambdaQueryWrapper<Lead>());
        }
        if (userId == null) {
            return List.of();
        }
        return leadMapper.selectList(new LambdaQueryWrapper<Lead>()
                .eq(Lead::getUserId, userId));
    }

    private List<Quote> getAccessibleQuotes(Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            return quoteMapper.selectList(new LambdaQueryWrapper<Quote>());
        }
        if (userId == null) {
            return List.of();
        }
        return quoteMapper.selectList(new LambdaQueryWrapper<Quote>()
                .eq(Quote::getUserId, userId));
    }

    private List<Task> getAccessibleTasks(Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            return taskMapper.selectList(new LambdaQueryWrapper<Task>());
        }
        if (userId == null) {
            return List.of();
        }
        Set<Long> projectIds = getAccessibleProjectIds(userId);
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(query -> {
            query.eq(Task::getAssigneeId, userId)
                    .or()
                    .eq(Task::getReporterId, userId);
            if (!projectIds.isEmpty()) {
                query.or().in(Task::getProjectId, projectIds);
            }
        });
        return taskMapper.selectList(wrapper);
    }

    private List<Risk> getAccessibleRisks(Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            return riskMapper.selectList(new LambdaQueryWrapper<Risk>());
        }
        Set<Long> projectIds = getAccessibleProjectIds(userId);
        if (projectIds.isEmpty()) {
            return List.of();
        }
        return riskMapper.selectList(new LambdaQueryWrapper<Risk>()
                .in(Risk::getProjectId, projectIds));
    }
}
