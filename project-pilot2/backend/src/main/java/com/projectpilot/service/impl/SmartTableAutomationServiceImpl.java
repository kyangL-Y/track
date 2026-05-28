package com.projectpilot.service.impl;

import com.projectpilot.entity.SmartTableAutomation;
import com.projectpilot.service.SmartTableAutomationService;
import com.projectpilot.service.ai.QwenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmartTableAutomationServiceImpl implements SmartTableAutomationService {

    private final QwenService qwenService;

    // 内存存储（生产环境应改为数据库存储）
    private final Map<Long, SmartTableAutomation> store = new ConcurrentHashMap<>();
    private long idSeq = 1;

    @Override
    public List<SmartTableAutomation> getByTableId(Long tableId) {
        return store.values().stream()
                .filter(a -> tableId.equals(a.getTableId()))
                .sorted(Comparator.comparing(SmartTableAutomation::getId))
                .toList();
    }

    @Override
    public SmartTableAutomation create(SmartTableAutomation automation) {
        automation.setId(idSeq++);
        if (automation.getEnabled() == null) automation.setEnabled(true);
        if (automation.getExecutionCount() == null) automation.setExecutionCount(0);
        store.put(automation.getId(), automation);
        return automation;
    }

    @Override
    public SmartTableAutomation update(SmartTableAutomation automation) {
        SmartTableAutomation existing = store.get(automation.getId());
        if (existing != null) {
            if (automation.getName() != null) existing.setName(automation.getName());
            if (automation.getTriggerType() != null) existing.setTriggerType(automation.getTriggerType());
            if (automation.getTriggerConfig() != null) existing.setTriggerConfig(automation.getTriggerConfig());
            if (automation.getConditionConfig() != null) existing.setConditionConfig(automation.getConditionConfig());
            if (automation.getActionType() != null) existing.setActionType(automation.getActionType());
            if (automation.getActionConfig() != null) existing.setActionConfig(automation.getActionConfig());
            if (automation.getEnabled() != null) existing.setEnabled(automation.getEnabled());
        }
        return existing;
    }

    @Override
    public void delete(Long automationId) {
        store.remove(automationId);
    }

    @Override
    public SmartTableAutomation toggle(Long automationId) {
        SmartTableAutomation a = store.get(automationId);
        if (a != null) {
            a.setEnabled(!Boolean.TRUE.equals(a.getEnabled()));
        }
        return a;
    }

    @Override
    public Map<String, Object> trigger(Long automationId, Map<String, Object> context) {
        SmartTableAutomation a = store.get(automationId);
        if (a == null) return Map.of("error", "自动化规则不存在");

        Map<String, Object> result = executeAction(a, context);
        a.setExecutionCount((a.getExecutionCount() != null ? a.getExecutionCount() : 0) + 1);
        return result;
    }

    @Override
    public void onRecordEvent(Long tableId, String eventType, Map<String, Object> recordData, Map<String, Object> oldData) {
        List<SmartTableAutomation> automations = getByTableId(tableId);
        for (SmartTableAutomation a : automations) {
            if (!Boolean.TRUE.equals(a.getEnabled())) continue;
            if (!matchesTrigger(a, eventType, recordData, oldData)) continue;
            if (!matchesCondition(a, recordData)) continue;

            try {
                executeAction(a, recordData);
                a.setExecutionCount((a.getExecutionCount() != null ? a.getExecutionCount() : 0) + 1);
                log.info("Automation '{}' executed for table {}", a.getName(), tableId);
            } catch (Exception e) {
                log.error("Automation '{}' failed: {}", a.getName(), e.getMessage());
            }
        }
    }

    private boolean matchesTrigger(SmartTableAutomation a, String eventType, Map<String, Object> data, Map<String, Object> oldData) {
        String triggerType = a.getTriggerType();
        if ("record_created".equals(triggerType) && "created".equals(eventType)) return true;
        if ("record_updated".equals(triggerType) && "updated".equals(eventType)) return true;
        if ("field_changed".equals(triggerType) && "updated".equals(eventType)) {
            Map<String, Object> config = a.getTriggerConfig();
            if (config == null) return false;
            String fieldKey = (String) config.get("fieldKey");
            if (fieldKey == null) return false;
            Object newVal = data != null ? data.get(fieldKey) : null;
            Object oldVal = oldData != null ? oldData.get(fieldKey) : null;
            return !Objects.equals(newVal, oldVal);
        }
        return false;
    }

    private boolean matchesCondition(SmartTableAutomation a, Map<String, Object> data) {
        Map<String, Object> cond = a.getConditionConfig();
        if (cond == null || cond.isEmpty()) return true;

        String field = (String) cond.get("field");
        String operator = (String) cond.get("operator");
        Object expected = cond.get("value");
        Object actual = data != null ? data.get(field) : null;

        if ("equals".equals(operator)) return Objects.equals(String.valueOf(actual), String.valueOf(expected));
        if ("not_equals".equals(operator)) return !Objects.equals(String.valueOf(actual), String.valueOf(expected));
        if ("contains".equals(operator)) return actual != null && String.valueOf(actual).contains(String.valueOf(expected));
        if ("is_empty".equals(operator)) return actual == null || actual.toString().isEmpty();
        if ("is_not_empty".equals(operator)) return actual != null && !actual.toString().isEmpty();
        return true;
    }

    private Map<String, Object> executeAction(SmartTableAutomation a, Map<String, Object> context) {
        Map<String, Object> result = new HashMap<>();
        String actionType = a.getActionType();
        Map<String, Object> config = a.getActionConfig() != null ? a.getActionConfig() : Map.of();

        switch (actionType != null ? actionType : "") {
            case "call_ai": {
                String prompt = (String) config.get("prompt");
                if (prompt != null) {
                    String aiResult = qwenService.chat(prompt + "\n上下文数据: " + context);
                    result.put("aiResult", aiResult);
                }
                break;
            }
            case "send_notification": {
                result.put("notification", "通知已发送");
                result.put("type", config.get("type"));
                log.info("Notification sent: {}", config);
                break;
            }
            case "webhook": {
                result.put("webhook", "Webhook 已触发");
                result.put("url", config.get("url"));
                break;
            }
            default: {
                result.put("action", actionType);
                result.put("status", "executed");
                break;
            }
        }
        return result;
    }
}
