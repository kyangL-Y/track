package com.projectpilot.service;

import com.projectpilot.entity.SmartTable;
import com.projectpilot.entity.SmartTableTemplate;
import java.util.List;

public interface SmartTableTemplateService {
    List<SmartTableTemplate> getAllTemplates();
    List<SmartTableTemplate> getTemplatesByCategory(String category);
    SmartTableTemplate getTemplateById(Long id);
    SmartTable createTableFromTemplate(Long templateId, String tableName, Long userId);
}
