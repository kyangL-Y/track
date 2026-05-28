package com.projectpilot.service.ai;

import com.projectpilot.service.ai.action.AiActionHandler;
import com.projectpilot.vo.AiExecutionResult;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiActionExecutionService {

    private final List<AiActionHandler> handlers;
    private final AiActionPolicyService policyService;
    private Map<String, AiActionHandler> registry;

    @PostConstruct
    public void init() {
        registry = new HashMap<>();
        for (AiActionHandler handler : handlers) {
            registry.put(handler.action(), handler);
        }
        log.info("Registered {} AI action handlers: {}", registry.size(), registry.keySet());
    }

    public AiExecutionResult dispatch(String action, AiActionContext ctx, Map<String, Object> args) {
        // Block dangerous actions
        if (policyService.isBlocked(action)) {
            return AiExecutionResult.failed("该操作（" + action + "）已被禁止执行");
        }

        AiActionHandler handler = registry.get(action);
        if (handler == null) {
            return AiExecutionResult.failed("未知操作：" + action);
        }

        // Check risk level
        AiActionPolicyService.RiskLevel risk = policyService.getRiskLevel(action);
        if (risk == AiActionPolicyService.RiskLevel.HIGH) {
            return AiExecutionResult.failed("该操作风险等级过高，已被拒绝");
        }
        if (risk == AiActionPolicyService.RiskLevel.MEDIUM) {
            // Build pending action for confirmation
            Map<String, Object> pendingAction = new HashMap<>();
            pendingAction.put("action", action);
            pendingAction.put("args", args);
            String desc = buildConfirmMessage(action, args);
            return AiExecutionResult.needConfirmation(desc, pendingAction);
        }

        // Execute directly for LOW risk
        try {
            return handler.execute(ctx, args);
        } catch (Exception e) {
            log.error("AI action execution failed: {} - {}", action, e.getMessage(), e);
            return AiExecutionResult.failed("执行失败：" + e.getMessage());
        }
    }

    public AiExecutionResult executeConfirmed(String action, AiActionContext ctx, Map<String, Object> args) {
        // Re-check blocked actions even on confirmation
        if (policyService.isBlocked(action)) {
            return AiExecutionResult.failed("该操作（" + action + "）已被禁止执行");
        }
        AiActionHandler handler = registry.get(action);
        if (handler == null) {
            return AiExecutionResult.failed("未知操作：" + action);
        }
        try {
            return handler.execute(ctx, args);
        } catch (Exception e) {
            log.error("AI confirmed action failed: {} - {}", action, e.getMessage(), e);
            return AiExecutionResult.failed("执行失败：" + e.getMessage());
        }
    }

    private String buildConfirmMessage(String action, Map<String, Object> args) {
        return switch (action) {
            case "update_task" -> "确认更新任务#" + args.get("id") + "？" + formatArgs(args);
            case "update_project" -> "确认更新项目#" + args.get("id") + "？" + formatArgs(args);
            default -> "确认执行 " + action + "？";
        };
    }

    private String formatArgs(Map<String, Object> args) {
        StringBuilder sb = new StringBuilder();
        args.forEach((k, v) -> {
            if (!"id".equals(k) && v != null) sb.append(" ").append(k).append("→").append(v);
        });
        return sb.toString();
    }
}
