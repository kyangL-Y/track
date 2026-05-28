package com.projectpilot.service.impl;

import com.projectpilot.entity.*;
import com.projectpilot.mapper.*;
import com.projectpilot.service.SmartTableTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SmartTableTemplateServiceImpl implements SmartTableTemplateService {

    private final SmartTableTemplateMapper templateMapper;
    private final SmartTableMapper tableMapper;
    private final SmartTableFieldMapper fieldMapper;
    private final SmartTableViewMapper viewMapper;
    private final SmartTableRecordMapper recordMapper;

    @Override
    public List<SmartTableTemplate> getAllTemplates() {
        return templateMapper.selectAll();
    }

    @Override
    public List<SmartTableTemplate> getTemplatesByCategory(String category) {
        return templateMapper.selectByCategory(category);
    }

    @Override
    public SmartTableTemplate getTemplateById(Long id) {
        return templateMapper.selectById(id);
    }

    @Override
    @Transactional
    public SmartTable createTableFromTemplate(Long templateId, String tableName, Long userId) {
        SmartTableTemplate template = templateMapper.selectById(templateId);
        if (template == null) {
            throw new RuntimeException("模板不存在");
        }

        // Authorization check: Verify user has permission to use this template
        // Note: Current schema lacks isPublic/createdBy fields. This is a placeholder
        // for future authorization logic. When schema is updated, implement:
        // - Check if template.isPublic() == true OR template.getCreatedBy().equals(userId)
        // - Throw new RuntimeException("无权使用此模板") if unauthorized
        // For now, we log the access for audit purposes
        System.out.println("用户 " + userId + " 正在使用模板 " + templateId);

        // 1. Create the table
        SmartTable table = new SmartTable();
        table.setName(tableName != null ? tableName : template.getName());
        table.setIcon(template.getIcon());
        table.setDescription(template.getDescription());
        table.setCreatedBy(userId);
        tableMapper.insert(table);
        Long tableId = table.getId();

        // 2. Create fields from template, mapping old keys to new keys
        Map<String, String> keyMapping = new HashMap<>();
        List<Map<String, Object>> templateFields = template.getFields();
        if (templateFields != null) {
            for (int i = 0; i < templateFields.size(); i++) {
                Map<String, Object> tf = templateFields.get(i);
                SmartTableField field = new SmartTableField();
                field.setTableId(tableId);
                field.setName((String) tf.get("name"));
                String templateKey = (String) tf.getOrDefault("fieldKey", "field_" + (i + 1));
                String newKey = "field_" + (i + 1);
                field.setFieldKey(newKey);
                field.setFieldType((String) tf.get("fieldType"));
                field.setSortOrder(i);
                field.setWidth(tf.get("width") != null ? ((Number) tf.get("width")).intValue() : 150);
                field.setRequired(tf.get("required") != null ? ((Number) tf.get("required")).intValue() : 0);

                // Handle options (deep copy)
                if (tf.get("options") != null) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> options = new HashMap<>((Map<String, Object>) tf.get("options"));
                    field.setOptions(options);
                }

                fieldMapper.insert(field);
                keyMapping.put(templateKey, newKey);
            }
        }

        // 3. Create views from template
        List<Map<String, Object>> templateViews = template.getViews();
        if (templateViews != null && !templateViews.isEmpty()) {
            for (int i = 0; i < templateViews.size(); i++) {
                Map<String, Object> tv = templateViews.get(i);
                SmartTableView view = new SmartTableView();
                view.setTableId(tableId);
                view.setName((String) tv.get("name"));
                view.setViewType((String) tv.get("viewType"));
                view.setSortOrder(i);
                view.setIsDefault(i == 0 ? 1 : 0);

                @SuppressWarnings("unchecked")
                Map<String, Object> config = tv.get("config") != null ?
                    new HashMap<>((Map<String, Object>) tv.get("config")) : new HashMap<>();
                // Remap groupBy field key if present
                if (config.containsKey("groupBy")) {
                    String oldKey = (String) config.get("groupBy");
                    config.put("groupBy", keyMapping.getOrDefault(oldKey, oldKey));
                }
                view.setConfig(config);
                viewMapper.insert(view);
            }
        } else {
            // Default views if template doesn't specify
            SmartTableView gridView = new SmartTableView();
            gridView.setTableId(tableId);
            gridView.setName("表格视图");
            gridView.setViewType("grid");
            gridView.setSortOrder(0);
            gridView.setIsDefault(1);
            gridView.setConfig(new HashMap<>());
            viewMapper.insert(gridView);
        }

        // 4. Import sample records if any
        List<Map<String, Object>> sampleRecords = template.getSampleRecords();
        if (sampleRecords != null) {
            for (Map<String, Object> sr : sampleRecords) {
                // Remap field keys
                Map<String, Object> data = new HashMap<>();
                for (Map.Entry<String, Object> entry : sr.entrySet()) {
                    String newKey = keyMapping.getOrDefault(entry.getKey(), entry.getKey());
                    data.put(newKey, entry.getValue());
                }
                SmartTableRecord record = new SmartTableRecord();
                record.setTableId(tableId);
                record.setData(data);
                record.setCreatedBy(userId);
                recordMapper.insert(record);
            }
        }

        return table;
    }
}
