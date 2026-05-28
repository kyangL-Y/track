package com.projectpilot.service.ai.action;

import com.projectpilot.dto.ProjectCreateRequest;
import com.projectpilot.entity.Project;
import com.projectpilot.service.ProjectService;
import com.projectpilot.service.ai.AiActionContext;
import com.projectpilot.service.ai.EntityResolverService;
import com.projectpilot.vo.AiExecutionResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class CreateProjectHandler implements AiActionHandler {

    private final ProjectService projectService;
    private final EntityResolverService entityResolver;

    @Override
    public String action() { return "create_project"; }

    @Override
    public AiExecutionResult execute(AiActionContext ctx, Map<String, Object> args) {
        String name = (String) args.get("name");
        if (name == null || name.isBlank()) {
            return AiExecutionResult.needInput("请提供项目名称");
        }

        ProjectCreateRequest req = new ProjectCreateRequest();
        req.setName(name);
        req.setType((String) args.getOrDefault("type", "其他"));
        req.setDescription((String) args.get("description"));

        if (args.get("budget") != null) {
            try { req.setBudget(new BigDecimal(args.get("budget").toString())); }
            catch (Exception ignored) {}
        }
        if (args.get("startDate") != null) {
            try { req.setStartDate(LocalDate.parse(args.get("startDate").toString())); }
            catch (Exception ignored) {}
        }
        if (args.get("endDate") != null) {
            try { req.setEndDate(LocalDate.parse(args.get("endDate").toString())); }
            catch (Exception ignored) {}
        }
        if (args.get("clientName") != null) {
            EntityResolverService.ResolveResult r = entityResolver.resolveClient(args.get("clientName").toString());
            if (r.getStatus() == EntityResolverService.ResolveStatus.RESOLVED) req.setClientId(r.getId());
            else if (r.getStatus() == EntityResolverService.ResolveStatus.AMBIGUOUS)
                return AiExecutionResult.needInput("找到多个匹配客户：" + String.join("、", r.getCandidates()));
        }

        Project project = projectService.createProject(req, null, ctx.getUserId());
        return AiExecutionResult.executed(
                "已创建项目「" + project.getName() + "」",
                "project", project.getId(),
                List.of(Map.of("type", "refresh", "target", "project:list"),
                        Map.of("type", "navigate", "target", "/projects/" + project.getId()))
        );
    }
}
