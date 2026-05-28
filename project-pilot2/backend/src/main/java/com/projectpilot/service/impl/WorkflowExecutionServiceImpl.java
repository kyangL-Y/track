package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.*;
import com.projectpilot.mapper.*;
import com.projectpilot.service.SmartNotificationService;
import com.projectpilot.service.WorkflowExecutionService;
import com.projectpilot.service.WorkflowService;
import com.projectpilot.service.cache.ProjectCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowExecutionServiceImpl extends ServiceImpl<WorkflowExecutionMapper, WorkflowExecution> implements WorkflowExecutionService {

    private final WorkflowExecutionMapper executionMapper;
    private final WorkflowMapper workflowMapper;
    private final WorkflowService workflowService;
    private final TaskMapper taskMapper;
    private final ProjectMapper projectMapper;
    private final LeadMapper leadMapper;
    private final ClientMapper clientMapper;
    private final SmartNotificationService notificationService;
    private final ProjectCacheService projectCacheService;
    private final ConditionEvaluator conditionEvaluator;

    @Autowired(required = false)
    private EmailServiceImpl emailService;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build();

    @Override
    @Transactional
    public WorkflowExecution executeWorkflow(Long workflowId, Map<String, Object> triggerData) {
        Map<String, Object> safeTriggerData = triggerData != null ? new HashMap<>(triggerData) : new HashMap<>();

        // 获取工作流定义
        Workflow workflow = workflowMapper.selectById(workflowId);
        if (workflow == null || !Integer.valueOf(1).equals(workflow.getStatus())) {
            throw new RuntimeException("工作流不存在或未启用");
        }

        // 创建执行记录
        WorkflowExecution execution = new WorkflowExecution();
        execution.setWorkflowId(workflowId);
        execution.setTriggerData(safeTriggerData);
        execution.setExecutionStatus("running");
        execution.setStepsExecuted(0);
        execution.setTotalSteps(calculateTotalSteps(workflow));
        execution.setStartedAt(LocalDateTime.now());

        executionMapper.insert(execution);

        // 条件求值：如果不满足条件则跳过执行
        if (!conditionEvaluator.evaluate(workflow.getConditionType(), workflow.getConditions(), safeTriggerData)) {
            execution.setExecutionStatus("completed");
            Map<String, Object> skipResult = new HashMap<>();
            skipResult.put("skipped", true);
            skipResult.put("reason", "条件不满足，已跳过");
            execution.setResult(skipResult);
            execution.setCompletedAt(LocalDateTime.now());
            executionMapper.updateById(execution);
            log.info("工作流条件不满足，跳过执行: {}", execution.getId());
            return execution;
        }

        // 异步执行工作流
        try {
            Map<String, Object> result = executeWorkflowSteps(workflow, safeTriggerData, execution);

            // 更新执行结果
            execution.setResult(result);
            execution.setExecutionStatus("completed");
            execution.setCompletedAt(LocalDateTime.now());
            execution.setStepsExecuted(execution.getTotalSteps());

            executionMapper.updateById(execution);

            log.info("工作流执行完成: {}", execution.getId());
        } catch (Exception e) {
            // 执行失败
            execution.setExecutionStatus("failed");
            execution.setErrorMessage(e.getMessage());
            execution.setCompletedAt(LocalDateTime.now());

            executionMapper.updateById(execution);

            log.error("工作流执行失败: {}", execution.getId(), e);
        }

        return execution;
    }

    @Override
    public List<WorkflowExecution> getExecutionHistory(Long workflowId) {
        LambdaQueryWrapper<WorkflowExecution> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WorkflowExecution::getWorkflowId, workflowId)
               .orderByDesc(WorkflowExecution::getStartedAt);

        return executionMapper.selectList(wrapper);
    }

    @Override
    public WorkflowExecution getExecutionDetail(Long executionId) {
        return executionMapper.selectById(executionId);
    }

    @Override
    public boolean cancelExecution(Long executionId) {
        WorkflowExecution execution = executionMapper.selectById(executionId);
        if (execution == null || !"running".equals(execution.getExecutionStatus())) {
            return false;
        }

        execution.setExecutionStatus("cancelled");
        execution.setCompletedAt(LocalDateTime.now());

        return executionMapper.updateById(execution) > 0;
    }

    @Override
    public WorkflowExecution retryExecution(Long executionId) {
        WorkflowExecution originalExecution = executionMapper.selectById(executionId);
        if (originalExecution == null) {
            throw new RuntimeException("原执行记录不存在");
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> triggerData = originalExecution.getTriggerData() instanceof Map
                ? (Map<String, Object>) originalExecution.getTriggerData()
                : new HashMap<>();
        return executeWorkflow(originalExecution.getWorkflowId(), triggerData);
    }

    @Override
    public List<WorkflowExecution> getRunningExecutions() {
        LambdaQueryWrapper<WorkflowExecution> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WorkflowExecution::getExecutionStatus, "running")
               .orderByAsc(WorkflowExecution::getStartedAt);

        return executionMapper.selectList(wrapper);
    }

    private Integer calculateTotalSteps(Workflow workflow) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> actions = (List<Map<String, Object>>) workflow.getActions();
        if (actions == null) return 0;

        int total = 0;
        for (Map<String, Object> action : actions) {
            total++; // 每个action算一步
            // 如果action包含子步骤（如条件分支），递归计算
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> subActions = (List<Map<String, Object>>) action.get("actions");
            if (subActions != null) {
                total += subActions.size();
            }
        }
        return total;
    }

    private Map<String, Object> executeWorkflowSteps(Workflow workflow, Map<String, Object> triggerData, WorkflowExecution execution) {
        Map<String, Object> context = triggerData != null ? new HashMap<>(triggerData) : new HashMap<>();
        context.put("executionId", execution.getId());
        context.put("workflowId", workflow.getId());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> actions = (List<Map<String, Object>>) workflow.getActions();

        if (actions == null) {
            return context;
        }

        for (int i = 0; i < actions.size(); i++) {
            Map<String, Object> action = actions.get(i);
            String actionType = (String) action.get("type");

            try {
                executeAction(actionType, action, context);

                // 更新执行进度
                execution.setStepsExecuted(i + 1);
                executionMapper.updateById(execution);

            } catch (Exception e) {
                log.error("工作流步骤执行失败: step {}", i + 1, e);
                throw e;
            }
        }

        return context;
    }

    private void executeAction(String actionType, Map<String, Object> action, Map<String, Object> context) {
        switch (actionType) {
            case "send_email":
                executeSendEmail(action, context);
                break;
            case "create_task":
                executeCreateTask(action, context);
                break;
            case "update_field":
                executeUpdateField(action, context);
                break;
            case "webhook":
                executeWebhook(action, context);
                break;
            case "delay":
                executeDelay(action, context);
                break;
            case "notification":
                executeNotification(action, context);
                break;
            default:
                log.warn("未知的动作类型: {}", actionType);
        }
    }

    private void executeSendEmail(Map<String, Object> action, Map<String, Object> context) {
        String to = (String) action.get("to");
        String subject = (String) action.get("subject");
        String body = (String) action.get("body");

        if (to == null || to.isBlank()) {
            throw new RuntimeException("邮件发送失败: 收件人地址(to)不能为空");
        }
        if (subject == null || subject.isBlank()) {
            throw new RuntimeException("邮件发送失败: 邮件主题(subject)不能为空");
        }
        if (body == null || body.isBlank()) {
            throw new RuntimeException("邮件发送失败: 邮件正文(body)不能为空");
        }

        if (emailService == null) {
            log.warn("EmailService 未注入，降级为仅记录日志: to={}, subject={}", to, subject);
        } else {
            emailService.sendSimple(to, subject, body);
        }

        context.put("emailSent", true);
        context.put("emailTo", to);
        context.put("emailSubject", subject);
    }

    private void executeCreateTask(Map<String, Object> action, Map<String, Object> context) {
        String title = (String) action.get("title");
        if (title == null || title.isBlank()) {
            throw new RuntimeException("创建任务失败: 任务标题(title)不能为空");
        }

        Task task = new Task();
        task.setTitle(title);
        task.setDescription((String) action.get("description"));
        task.setStatus(action.getOrDefault("status", "todo").toString());
        task.setType(action.getOrDefault("type", "task").toString());

        Object projectId = action.get("projectId");
        if (projectId != null) {
            task.setProjectId(Long.valueOf(projectId.toString()));
        }

        Object assigneeId = action.get("assigneeId");
        if (assigneeId != null) {
            task.setAssigneeId(Long.valueOf(assigneeId.toString()));
        }

        Object reporterId = action.get("reporterId");
        if (reporterId != null) {
            task.setReporterId(Long.valueOf(reporterId.toString()));
        }

        String priority = (String) action.get("priority");
        if (priority != null && !priority.isBlank()) {
            task.setPriority(priority);
        }

        String dueDate = (String) action.get("dueDate");
        if (dueDate != null && !dueDate.isBlank()) {
            try {
                task.setDueDate(LocalDate.parse(dueDate));
            } catch (DateTimeParseException e) {
                log.warn("任务截止日期格式无效, 已忽略: {}", dueDate);
            }
        }

        taskMapper.insert(task);
        log.info("任务已创建: id={}, title={}", task.getId(), title);

        context.put("createdTaskId", task.getId());
        context.put("createdTaskTitle", title);
    }

    private void executeUpdateField(Map<String, Object> action, Map<String, Object> context) {
        String entityType = (String) action.get("entityType");
        Object entityIdObj = action.get("entityId");
        String fieldName = (String) action.get("fieldName");
        Object fieldValue = action.get("fieldValue");

        if (entityType == null || entityType.isBlank()) {
            throw new RuntimeException("更新字段失败: entityType不能为空");
        }
        if (entityIdObj == null) {
            throw new RuntimeException("更新字段失败: entityId不能为空");
        }
        if (fieldName == null || fieldName.isBlank()) {
            throw new RuntimeException("更新字段失败: fieldName不能为空");
        }

        Long entityId = Long.valueOf(entityIdObj.toString());
        String valueStr = fieldValue != null ? fieldValue.toString() : null;

        switch (entityType) {
            case "task":
                updateTaskField(entityId, fieldName, valueStr);
                break;
            case "project":
                updateProjectField(entityId, fieldName, valueStr);
                break;
            case "lead":
                updateLeadField(entityId, fieldName, valueStr);
                break;
            case "client":
                updateClientField(entityId, fieldName, valueStr);
                break;
            default:
                throw new RuntimeException("更新字段失败: 不支持的实体类型 " + entityType);
        }

        log.info("字段已更新: entityType={}, entityId={}, field={}, value={}", entityType, entityId, fieldName, fieldValue);
        context.put("updatedEntity", entityType);
        context.put("updatedEntityId", entityId);
        context.put("updatedField", fieldName);
    }

    private void updateTaskField(Long entityId, String fieldName, String value) {
        Task task = taskMapper.selectById(entityId);
        if (task == null) {
            throw new RuntimeException("任务不存在: id=" + entityId);
        }
        switch (fieldName) {
            case "status" -> task.setStatus(value);
            case "priority" -> task.setPriority(value);
            case "title" -> task.setTitle(value);
            case "description" -> task.setDescription(value);
            case "type" -> task.setType(value);
            case "assigneeId" -> task.setAssigneeId(value != null ? Long.valueOf(value) : null);
            case "dueDate" -> task.setDueDate(value != null ? LocalDate.parse(value) : null);
            default -> throw new RuntimeException("任务不支持更新字段: " + fieldName);
        }
        taskMapper.updateById(task);
    }

    private void updateProjectField(Long entityId, String fieldName, String value) {
        Project project = projectMapper.selectById(entityId);
        if (project == null) {
            throw new RuntimeException("项目不存在: id=" + entityId);
        }
        switch (fieldName) {
            case "status" -> project.setStatus(value);
            case "name" -> project.setName(value);
            case "description" -> project.setDescription(value);
            default -> throw new RuntimeException("项目不支持更新字段: " + fieldName);
        }
        projectMapper.updateById(project);
        projectCacheService.evictProjectById(entityId);
    }

    private void updateLeadField(Long entityId, String fieldName, String value) {
        Lead lead = leadMapper.selectById(entityId);
        if (lead == null) {
            throw new RuntimeException("线索不存在: id=" + entityId);
        }
        switch (fieldName) {
            case "status" -> lead.setStatus(value != null ? Integer.valueOf(value) : null);
            case "title" -> lead.setTitle(value);
            case "description" -> lead.setDescription(value);
            case "userId" -> lead.setUserId(value != null ? Long.valueOf(value) : null);
            default -> throw new RuntimeException("线索不支持更新字段: " + fieldName);
        }
        leadMapper.updateById(lead);
    }

    private void updateClientField(Long entityId, String fieldName, String value) {
        Client client = clientMapper.selectById(entityId);
        if (client == null) {
            throw new RuntimeException("客户不存在: id=" + entityId);
        }
        switch (fieldName) {
            case "name" -> client.setName(value);
            case "strategicLevel" -> client.setStrategicLevel(value);
            case "industry" -> client.setIndustry(value);
            case "remark" -> client.setRemark(value);
            case "healthScore" -> client.setHealthScore(value != null ? Integer.valueOf(value) : null);
            default -> throw new RuntimeException("客户不支持更新字段: " + fieldName);
        }
        clientMapper.updateById(client);
    }

    @SuppressWarnings("unchecked")
    private void executeWebhook(Map<String, Object> action, Map<String, Object> context) {
        String url = (String) action.get("url");
        if (url == null || url.isBlank()) {
            throw new RuntimeException("Webhook调用失败: url不能为空");
        }

        String method = ((String) action.getOrDefault("method", "POST")).toUpperCase();
        Map<String, String> headers = (Map<String, String>) action.get("headers");
        Object bodyObj = action.get("body");
        String bodyStr = bodyObj != null ? bodyObj.toString() : "";

        Request.Builder requestBuilder = new Request.Builder().url(url);

        if (headers != null) {
            headers.forEach(requestBuilder::addHeader);
        }

        RequestBody requestBody = null;
        if (!"GET".equals(method) && !"HEAD".equals(method)) {
            MediaType mediaType = MediaType.parse(
                    headers != null && headers.containsKey("Content-Type")
                            ? headers.get("Content-Type")
                            : "application/json; charset=utf-8");
            requestBody = RequestBody.create(bodyStr, mediaType);
        }

        switch (method) {
            case "GET" -> requestBuilder.get();
            case "POST" -> requestBuilder.post(requestBody);
            case "PUT" -> requestBuilder.put(requestBody);
            case "PATCH" -> requestBuilder.patch(requestBody);
            case "DELETE" -> {
                if (requestBody != null) {
                    requestBuilder.delete(requestBody);
                } else {
                    requestBuilder.delete();
                }
            }
            default -> throw new RuntimeException("Webhook调用失败: 不支持的HTTP方法 " + method);
        }

        try (Response response = httpClient.newCall(requestBuilder.build()).execute()) {
            int statusCode = response.code();
            String responseBody = response.body() != null ? response.body().string() : "";

            context.put("webhookStatusCode", statusCode);
            context.put("webhookResponse", responseBody);

            if (!response.isSuccessful()) {
                log.warn("Webhook返回非成功状态: url={}, status={}, body={}", url, statusCode, responseBody);
            }

            log.info("Webhook已调用: url={}, method={}, status={}", url, method, statusCode);
        } catch (IOException e) {
            throw new RuntimeException("Webhook调用失败: " + e.getMessage(), e);
        }
    }

    private void executeDelay(Map<String, Object> action, Map<String, Object> context) {
        Object durationObj = action.get("duration");
        if (durationObj == null) {
            throw new RuntimeException("延迟执行失败: duration(秒)不能为空");
        }

        long durationSeconds = Long.parseLong(durationObj.toString());
        if (durationSeconds <= 0) {
            throw new RuntimeException("延迟执行失败: duration必须为正整数");
        }
        if (durationSeconds > 3600) {
            throw new RuntimeException("延迟执行失败: duration不能超过3600秒");
        }

        log.info("延迟执行开始: {}秒", durationSeconds);
        try {
            Thread.sleep(durationSeconds * 1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("延迟执行被中断", e);
        }
        log.info("延迟执行完成: {}秒", durationSeconds);

        context.put("delayCompleted", true);
        context.put("delayDuration", durationSeconds);
    }

    private void executeNotification(Map<String, Object> action, Map<String, Object> context) {
        Object userIdObj = action.get("userId");
        String title = (String) action.get("title");
        String content = (String) action.get("content");

        if (userIdObj == null) {
            throw new RuntimeException("发送通知失败: userId不能为空");
        }
        if (title == null || title.isBlank()) {
            throw new RuntimeException("发送通知失败: title不能为空");
        }
        if (content == null || content.isBlank()) {
            throw new RuntimeException("发送通知失败: content不能为空");
        }

        Long userId = Long.valueOf(userIdObj.toString());
        String type = (String) action.getOrDefault("type", "workflow");

        Map<String, Object> data = new HashMap<>();
        data.put("workflowId", context.get("workflowId"));
        data.put("executionId", context.get("executionId"));
        data.put("source", "workflow_action");

        notificationService.sendNotification(userId, type, title, content, data);
        log.info("通知已发送: userId={}, title={}", userId, title);

        context.put("notificationSent", true);
        context.put("notificationUserId", userId);
    }
}
