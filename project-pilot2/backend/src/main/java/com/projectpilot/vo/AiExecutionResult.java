package com.projectpilot.vo;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class AiExecutionResult {

    public enum Status {
        EXECUTED, NEED_CONFIRMATION, NEED_INPUT, FAILED
    }

    private Status status;
    private String message;
    private String entityType;
    private Long entityId;
    private List<Map<String, Object>> uiHints;
    private Map<String, Object> pendingAction;

    public static AiExecutionResult executed(String message, String entityType, Long entityId, List<Map<String, Object>> uiHints) {
        AiExecutionResult r = new AiExecutionResult();
        r.setStatus(Status.EXECUTED);
        r.setMessage(message);
        r.setEntityType(entityType);
        r.setEntityId(entityId);
        r.setUiHints(uiHints);
        return r;
    }

    public static AiExecutionResult needConfirmation(String message, Map<String, Object> pendingAction) {
        AiExecutionResult r = new AiExecutionResult();
        r.setStatus(Status.NEED_CONFIRMATION);
        r.setMessage(message);
        r.setPendingAction(pendingAction);
        return r;
    }

    public static AiExecutionResult needInput(String message) {
        AiExecutionResult r = new AiExecutionResult();
        r.setStatus(Status.NEED_INPUT);
        r.setMessage(message);
        return r;
    }

    public static AiExecutionResult failed(String message) {
        AiExecutionResult r = new AiExecutionResult();
        r.setStatus(Status.FAILED);
        r.setMessage(message);
        return r;
    }
}
