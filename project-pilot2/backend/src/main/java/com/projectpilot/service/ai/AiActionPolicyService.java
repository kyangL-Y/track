package com.projectpilot.service.ai;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;

@Service
public class AiActionPolicyService {

    public enum RiskLevel { LOW, MEDIUM, HIGH }

    private static final Map<String, RiskLevel> RISK_MAP = Map.of(
            "create_task", RiskLevel.LOW,
            "create_project", RiskLevel.LOW,
            "create_document", RiskLevel.LOW,
            "create_client", RiskLevel.LOW,
            "create_smart_table", RiskLevel.LOW,
            "update_task", RiskLevel.MEDIUM,
            "update_project", RiskLevel.MEDIUM
    );

    private static final Set<String> BLOCKED_ACTIONS = Set.of(
            "delete_task", "delete_project", "delete_document", "delete_client"
    );

    public RiskLevel getRiskLevel(String action) {
        return RISK_MAP.getOrDefault(action, RiskLevel.HIGH);
    }

    public boolean isBlocked(String action) {
        return BLOCKED_ACTIONS.contains(action);
    }
}
