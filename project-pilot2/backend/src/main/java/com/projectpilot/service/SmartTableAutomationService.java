package com.projectpilot.service;

import com.projectpilot.entity.SmartTableAutomation;

import java.util.List;
import java.util.Map;

public interface SmartTableAutomationService {

    List<SmartTableAutomation> getByTableId(Long tableId);

    SmartTableAutomation create(SmartTableAutomation automation);

    SmartTableAutomation update(SmartTableAutomation automation);

    void delete(Long automationId);

    SmartTableAutomation toggle(Long automationId);

    Map<String, Object> trigger(Long automationId, Map<String, Object> context);

    /**
     * 当记录发生变化时检查并执行匹配的自动化
     */
    void onRecordEvent(Long tableId, String eventType, Map<String, Object> recordData, Map<String, Object> oldData);
}
