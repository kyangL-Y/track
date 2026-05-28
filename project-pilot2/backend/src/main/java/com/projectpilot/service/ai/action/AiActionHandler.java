package com.projectpilot.service.ai.action;

import com.projectpilot.service.ai.AiActionContext;
import com.projectpilot.vo.AiExecutionResult;

import java.util.Map;

public interface AiActionHandler {
    String action();
    AiExecutionResult execute(AiActionContext ctx, Map<String, Object> args);
}
