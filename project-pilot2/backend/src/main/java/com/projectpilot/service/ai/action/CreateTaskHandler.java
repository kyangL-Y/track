package com.projectpilot.service.ai.action;

import com.projectpilot.dto.TaskDTO;
import com.projectpilot.entity.Task;
import com.projectpilot.service.TaskService;
import com.projectpilot.service.ai.AiActionContext;
import com.projectpilot.service.ai.EntityResolverService;
import com.projectpilot.vo.AiExecutionResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class CreateTaskHandler implements AiActionHandler {

    private final TaskService taskService;
    private final EntityResolverService entityResolver;

    @Override
    public String action() { return "create_task"; }

    @Override
    public AiExecutionResult execute(AiActionContext ctx, Map<String, Object> args) {
        String title = (String) args.get("title");
        if (title == null || title.isBlank()) {
            return AiExecutionResult.needInput("请提供任务标题");
        }

        TaskDTO dto = new TaskDTO();
        dto.setTitle(title);
        dto.setDescription((String) args.get("description"));
        dto.setPriority((String) args.getOrDefault("priority", "P2"));
        dto.setStatus("todo");

        if (args.get("dueDate") != null) {
            try { dto.setDueDate(LocalDate.parse(args.get("dueDate").toString())); }
            catch (Exception ignored) {}
        }

        // Resolve assignee
        if (args.get("assignee") != null) {
            String assigneeName = args.get("assignee").toString();
            EntityResolverService.ResolveResult r = entityResolver.resolveUser(assigneeName);
            switch (r.getStatus()) {
                case RESOLVED -> dto.setAssigneeId(r.getId());
                case AMBIGUOUS -> { return AiExecutionResult.needInput("找到多个匹配用户：" + String.join("、", r.getCandidates()) + "，请指定具体用户"); }
                case NOT_FOUND -> { return AiExecutionResult.needInput("未找到用户「" + assigneeName + "」"); }
            }
        }

        // Resolve project
        if (args.get("projectId") != null) {
            dto.setProjectId(Long.valueOf(args.get("projectId").toString()));
        } else if (args.get("projectName") != null) {
            EntityResolverService.ResolveResult r = entityResolver.resolveProject(args.get("projectName").toString());
            if (r.getStatus() == EntityResolverService.ResolveStatus.RESOLVED) dto.setProjectId(r.getId());
            else if (r.getStatus() == EntityResolverService.ResolveStatus.AMBIGUOUS)
                return AiExecutionResult.needInput("找到多个匹配项目：" + String.join("、", r.getCandidates()));
        }

        Task task = taskService.createTask(dto, ctx.getUserId());
        return AiExecutionResult.executed(
                "已创建任务「" + task.getTitle() + "」",
                "task", task.getId(),
                List.of(Map.of("type", "refresh", "target", "task:list"),
                        Map.of("type", "navigate", "target", "/tasks/" + task.getId()))
        );
    }
}
