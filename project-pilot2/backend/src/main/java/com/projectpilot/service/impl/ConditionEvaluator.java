package com.projectpilot.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class ConditionEvaluator {

    @SuppressWarnings("unchecked")
    public boolean evaluate(String conditionType, Object conditionsObj, Map<String, Object> entityData) {
        if (conditionsObj == null) return true;

        List<Map<String, Object>> conditions;
        try {
            conditions = (List<Map<String, Object>>) conditionsObj;
        } catch (ClassCastException e) {
            log.warn("条件格式不正确，跳过条件判断");
            return true;
        }

        if (conditions.isEmpty()) return true;
        if (entityData == null || entityData.isEmpty()) return true;

        if ("or".equals(conditionType)) {
            return conditions.stream().anyMatch(c -> evaluateSingle(c, entityData));
        }
        return conditions.stream().allMatch(c -> evaluateSingle(c, entityData));
    }

    private boolean evaluateSingle(Map<String, Object> condition, Map<String, Object> entityData) {
        String field = (String) condition.get("field");
        String operator = (String) condition.get("operator");
        Object expectedValue = condition.get("value");
        Object actualValue = entityData.get(field);

        if (field == null || operator == null) return true;
        if (actualValue == null) {
            return "equals".equals(operator) && expectedValue == null;
        }

        String actual = actualValue.toString();
        String expected = expectedValue != null ? expectedValue.toString() : "";

        return switch (operator) {
            case "equals" -> actual.equals(expected);
            case "not_equals" -> !actual.equals(expected);
            case "contains" -> actual.contains(expected);
            case "not_contains" -> !actual.contains(expected);
            case "greater_than" -> compareNumeric(actual, expected) > 0;
            case "less_than" -> compareNumeric(actual, expected) < 0;
            default -> {
                log.warn("未知操作符: {}", operator);
                yield true;
            }
        };
    }

    private int compareNumeric(String a, String b) {
        try {
            return new BigDecimal(a).compareTo(new BigDecimal(b));
        } catch (NumberFormatException e) {
            return a.compareTo(b);
        }
    }
}