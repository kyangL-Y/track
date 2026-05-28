package com.projectpilot.service;

import com.projectpilot.entity.SmartTableForm;
import com.projectpilot.entity.SmartTableRecord;
import java.util.List;
import java.util.Map;

public interface SmartTableFormService {
    List<SmartTableForm> getFormsByTableId(Long tableId, Long userId);
    SmartTableForm getFormById(Long id);
    SmartTableForm getFormByToken(String token);
    SmartTableForm createForm(Long tableId, SmartTableForm form, Long userId);
    SmartTableForm updateForm(Long tableId, Long formId, SmartTableForm form, Long userId);
    void deleteForm(Long tableId, Long formId, Long userId);
    SmartTableRecord submitForm(String token, Map<String, Object> data);
    List<SmartTableRecord> getFormResponses(Long tableId, Long formId, Long userId);
}
