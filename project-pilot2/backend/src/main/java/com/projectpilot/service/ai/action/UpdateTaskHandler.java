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
public class UpdateTaskHandler implements AiActionHandler {

    private final TaskService taskService;
    private final EntityResolverService entityResolver;

    @Override
    public String action() { return "update_task"; }

    @Override
    public AiExecutionResult execute(AiActionContext ctx, Map<String, Object> args) {
        if (args.get("id") == null) {
            return AiExecutionResult.needInput("请提供要更新的任务ID");
        }
        Long taskId = Long.valueOf(args.get("id").toString());

        TaskDTO dto = new TaskDTO();
        if (args.get("status") != null) dto.setStatus(args.get("status").toString());
        if (args.get("priority") != null) dto.setPriority(args.get("priority").toString());
        if (args.get("dueDate") != null) {
            try { dto.setDueDate(LocalDate.parse(args.get("dueDate").toString())); }
            catch (Exception ignored) {}
        }
        if (args.get("assignee") != null) {
            EntityResolverService.ResolveResult r = entityResolver.resolveUser(args.get("assignee").toString());
            if (r.getStatus() == EntityResolverService.ResolveStatus.RESOLVED) dto.setAssigneeId(r.getId());
        }

        Task task = taskService.updateTask(taskId, dto, ctx.getUserId());
        return AiExecutionResult.executed(
                "已更新任务「" + task.getTitle() + "」",
                "task", task.getId(),
                List.of(Map.of("type", "refresh", "target", "task:list"))
        );
    }
}
