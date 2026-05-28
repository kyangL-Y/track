package com.projectpilot.service.ai.action;

import com.projectpilot.dto.ProjectCreateRequest;
import com.projectpilot.entity.Project;
import com.projectpilot.service.ProjectService;
import com.projectpilot.service.ai.AiActionContext;
import com.projectpilot.vo.AiExecutionResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class UpdateProjectHandler implements AiActionHandler {

    private final ProjectService projectService;

    @Override
    public String action() { return "update_project"; }

    @Override
    public AiExecutionResult execute(AiActionContext ctx, Map<String, Object> args) {
        if (args.get("id") == null) {
            return AiExecutionResult.needInput("请提供要更新的项目ID");
        }
        Long projectId = Long.valueOf(args.get("id").toString());

        ProjectCreateRequest req = new ProjectCreateRequest();
        if (args.get("status") != null) {
            // Use updateProjectStatus for status changes
            projectService.updateProjectStatus(projectId, args.get("status").toString(), ctx.getUserId());
            return AiExecutionResult.executed(
                    "已更新项目状态为「" + args.get("status") + "」",
                    "project", projectId,
                    List.of(Map.of("type", "refresh", "target", "project:list"))
            );
        }

        // For other fields, use updateProject
        req.setName((String) args.get("name"));
        req.setType((String) args.get("type"));
        if (args.get("budget") != null) {
            try { req.setBudget(new BigDecimal(args.get("budget").toString())); }
            catch (Exception ignored) {}
        }
        if (args.get("endDate") != null) {
            try { req.setEndDate(LocalDate.parse(args.get("endDate").toString())); }
            catch (Exception ignored) {}
        }

        Project project = projectService.updateProject(projectId, req, ctx.getUserId());
        return AiExecutionResult.executed(
                "已更新项目「" + project.getName() + "」",
                "project", project.getId(),
                List.of(Map.of("type", "refresh", "target", "project:list"))
        );
    }
}
