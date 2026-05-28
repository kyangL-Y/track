package com.projectpilot.service.impl;

import com.projectpilot.common.ResultCode;
import com.projectpilot.entity.SmartTable;
import com.projectpilot.entity.SmartTableField;
import com.projectpilot.entity.SmartTableRecord;
import com.projectpilot.entity.SmartTableView;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.SmartTableFieldMapper;
import com.projectpilot.mapper.SmartTableMapper;
import com.projectpilot.mapper.SmartTableRecordMapper;
import com.projectpilot.mapper.SmartTableViewMapper;
import com.projectpilot.service.FormulaService;
import com.projectpilot.service.SmartTableService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SmartTableServiceImpl implements SmartTableService {

    private final SmartTableMapper tableMapper;
    private final SmartTableFieldMapper fieldMapper;
    private final SmartTableViewMapper viewMapper;
    private final SmartTableRecordMapper recordMapper;
    private final FormulaService formulaService;

    // ==================== 表格管理 ====================

    @Override
    public List<SmartTable> getAllTables() {
        return tableMapper.selectAllTables();
    }

    @Override
    public SmartTable getTableById(Long id) {
        return tableMapper.selectById(id);
    }

    @Override
    @Transactional
    public SmartTable createTable(SmartTable table, Long userId) {
        table.setCreatedBy(userId);
        if (table.getIcon() == null) {
            table.setIcon("icon-table");
        }
        tableMapper.insert(table);

        // 创建默认字段
        createDefaultFields(table.getId());

        // 创建默认视图
        createDefaultView(table.getId());

        return table;
    }

    private void createDefaultFields(Long tableId) {
        // 1) 标题字段（Primary）
        SmartTableField titleField = new SmartTableField();
        titleField.setTableId(tableId);
        titleField.setName("标题");
        titleField.setFieldKey("field_title");
        titleField.setFieldType("text");
        titleField.setSortOrder(0);
        titleField.setRequired(1);
        titleField.setWidth(260);
        fieldMapper.insert(titleField);

        // 2) 状态字段（To do / In progress / Done）
        SmartTableField statusField = new SmartTableField();
        statusField.setTableId(tableId);
        statusField.setName("状态");
        statusField.setFieldKey("field_status");
        statusField.setFieldType("select");
        statusField.setSortOrder(1);
        statusField.setRequired(1);
        statusField.setWidth(120);
        Map<String, Object> statusOptions = new HashMap<>();
        List<Map<String, String>> options = new ArrayList<>();
        options.add(createOption("todo", "待开始", "#909399"));
        options.add(createOption("in_progress", "进行中", "#E6A23C"));
        options.add(createOption("done", "已完成", "#67C23A"));
        statusOptions.put("options", options);
        statusField.setOptions(statusOptions);
        fieldMapper.insert(statusField);

        // 3) 负责人字段（Assignee）
        SmartTableField personField = new SmartTableField();
        personField.setTableId(tableId);
        personField.setName("负责人");
        personField.setFieldKey("field_person");
        personField.setFieldType("person");
        personField.setSortOrder(2);
        personField.setWidth(120);
        fieldMapper.insert(personField);

        // 4) 截止日期字段（Due date）
        SmartTableField dateField = new SmartTableField();
        dateField.setTableId(tableId);
        dateField.setName("截止日期");
        dateField.setFieldKey("field_date");
        dateField.setFieldType("date");
        dateField.setSortOrder(3);
        dateField.setWidth(130);
        fieldMapper.insert(dateField);

        // 5) 优先级字段（Priority）
        SmartTableField priorityField = new SmartTableField();
        priorityField.setTableId(tableId);
        priorityField.setName("优先级");
        priorityField.setFieldKey("field_priority");
        priorityField.setFieldType("select");
        priorityField.setSortOrder(4);
        priorityField.setWidth(110);
        Map<String, Object> priorityOptions = new HashMap<>();
        List<Map<String, String>> priorityList = new ArrayList<>();
        priorityList.add(createOption("high", "高", "#F56C6C"));
        priorityList.add(createOption("medium", "中", "#E6A23C"));
        priorityList.add(createOption("low", "低", "#409EFF"));
        priorityOptions.put("options", priorityList);
        priorityField.setOptions(priorityOptions);
        fieldMapper.insert(priorityField);
    }

    private Map<String, String> createOption(String id, String name, String color) {
        Map<String, String> option = new HashMap<>();
        option.put("id", id);
        option.put("name", name);
        option.put("color", color);
        return option;
    }

    private void createDefaultView(Long tableId) {
        // 表格视图
        SmartTableView gridView = new SmartTableView();
        gridView.setTableId(tableId);
        gridView.setName("表格视图");
        gridView.setViewType("grid");
        gridView.setSortOrder(0);
        gridView.setIsDefault(1);
        gridView.setConfig(new HashMap<>());
        viewMapper.insert(gridView);

        // 看板视图
        SmartTableView kanbanView = new SmartTableView();
        kanbanView.setTableId(tableId);
        kanbanView.setName("看板视图");
        kanbanView.setViewType("kanban");
        kanbanView.setSortOrder(1);
        kanbanView.setIsDefault(0);
        Map<String, Object> kanbanConfig = new HashMap<>();
        kanbanConfig.put("groupBy", "field_status");
        kanbanView.setConfig(kanbanConfig);
        viewMapper.insert(kanbanView);
    }

    @Override
    public SmartTable updateTable(SmartTable table) {
        tableMapper.updateById(table);
        return tableMapper.selectById(table.getId());
    }

    @Override
    @Transactional
    public void deleteTable(Long id) {
        // 级联软删除关联数据
        List<SmartTableField> fields = fieldMapper.selectByTableId(id);
        for (SmartTableField field : fields) {
            fieldMapper.deleteById(field.getId());
        }

        List<SmartTableView> views = viewMapper.selectByTableId(id);
        for (SmartTableView view : views) {
            viewMapper.deleteById(view.getId());
        }

        List<SmartTableRecord> records = recordMapper.selectByTableId(id);
        for (SmartTableRecord record : records) {
            recordMapper.deleteById(record.getId());
        }

        tableMapper.deleteById(id);
    }

    // ==================== 字段管理 ====================

    @Override
    public List<SmartTableField> getFieldsByTableId(Long tableId) {
        return fieldMapper.selectByTableId(tableId);
    }

    @Override
    public SmartTableField addField(SmartTableField field) {
        // 生成字段key
        Integer count = fieldMapper.countByTableId(field.getTableId());
        field.setFieldKey("field_" + (count + 1));

        // 设置排序
        Integer maxOrder = fieldMapper.getMaxSortOrder(field.getTableId());
        field.setSortOrder(maxOrder == null ? 0 : maxOrder + 1);

        if (field.getWidth() == null) {
            field.setWidth(150);
        }

        fieldMapper.insert(field);
        if ("formula".equals(field.getFieldType())) {
            String formula = null;
            if (field.getOptions() != null) {
                Object f = field.getOptions().get("formula");
                if (f != null) formula = f.toString();
            }
            String error = formulaService.validateFormula(formula, field.getTableId(), field.getFieldKey());
            if (error != null) {
                throw new RuntimeException(error);
            }
            formulaService.recalculateAllRecords(field.getTableId());
        }
        return field;
    }

    @Override
    public SmartTableField updateField(SmartTableField field) {
        SmartTableField existing = fieldMapper.selectById(field.getId());
        if (existing == null || !Objects.equals(existing.getTableId(), field.getTableId())) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        fieldMapper.updateById(field);
        SmartTableField updated = fieldMapper.selectById(field.getId());
        if ("formula".equals(updated.getFieldType())) {
            String formula = null;
            if (updated.getOptions() != null) {
                Object f = updated.getOptions().get("formula");
                if (f != null) formula = f.toString();
            }
            String error = formulaService.validateFormula(formula, updated.getTableId(), updated.getFieldKey());
            if (error != null) {
                throw new RuntimeException(error);
            }
            formulaService.recalculateAllRecords(updated.getTableId());
        }
        return updated;
    }

    @Override
    public void deleteField(Long tableId, Long fieldId) {
        SmartTableField existing = fieldMapper.selectById(fieldId);
        if (existing == null || !Objects.equals(existing.getTableId(), tableId)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        fieldMapper.deleteById(fieldId);
    }

    @Override
    @Transactional
    public void reorderFields(Long tableId, List<Long> fieldIds) {
        for (int i = 0; i < fieldIds.size(); i++) {
            SmartTableField existing = fieldMapper.selectById(fieldIds.get(i));
            if (existing == null || !Objects.equals(existing.getTableId(), tableId)) {
                throw new BusinessException(ResultCode.NOT_FOUND);
            }
            SmartTableField field = new SmartTableField();
            field.setId(fieldIds.get(i));
            field.setSortOrder(i);
            fieldMapper.updateById(field);
        }
    }

    // ==================== 视图管理 ====================

    @Override
    public List<SmartTableView> getViewsByTableId(Long tableId) {
        return viewMapper.selectByTableId(tableId);
    }

    @Override
    public SmartTableView getViewById(Long viewId) {
        return viewMapper.selectById(viewId);
    }

    @Override
    public SmartTableView createView(SmartTableView view) {
        if (view.getConfig() == null) {
            view.setConfig(new HashMap<>());
        }
        viewMapper.insert(view);
        return view;
    }

    @Override
    public SmartTableView updateView(SmartTableView view) {
        SmartTableView existing = viewMapper.selectById(view.getId());
        if (existing == null || !Objects.equals(existing.getTableId(), view.getTableId())) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        viewMapper.updateById(view);
        return viewMapper.selectById(view.getId());
    }

    @Override
    public void deleteView(Long tableId, Long viewId) {
        SmartTableView existing = viewMapper.selectById(viewId);
        if (existing == null || !Objects.equals(existing.getTableId(), tableId)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        viewMapper.deleteById(viewId);
    }

    // ==================== 记录管理 ====================

    @Override
    public List<SmartTableRecord> getRecordsByTableId(Long tableId) {
        return recordMapper.selectByTableId(tableId);
    }

    @Override
    public SmartTableRecord getRecordById(Long recordId) {
        return recordMapper.selectById(recordId);
    }

    @Override
    public SmartTableRecord createRecord(Long tableId, Map<String, Object> data, Long userId) {
        SmartTableRecord record = new SmartTableRecord();
        record.setTableId(tableId);
        record.setCreatedBy(userId);

        // 处理自动字段
        List<SmartTableField> fields = fieldMapper.selectByTableId(tableId);
        if (data == null) data = new HashMap<>();
        String now = java.time.LocalDateTime.now().toString();
        for (SmartTableField f : fields) {
            switch (f.getFieldType()) {
                case "created_time":
                    data.put(f.getFieldKey(), now);
                    break;
                case "modified_time":
                    data.put(f.getFieldKey(), now);
                    break;
                case "auto_number":
                    Integer count = recordMapper.countByTableId(tableId);
                    data.put(f.getFieldKey(), (count != null ? count : 0) + 1);
                    break;
            }
        }

        record.setData(data);
        recordMapper.insert(record);
        formulaService.recalculateRecord(tableId, record);
        recordMapper.updateById(record);
        return record;
    }

    @Override
    public SmartTableRecord updateRecord(Long tableId, Long recordId, Map<String, Object> data) {
        SmartTableRecord record = recordMapper.selectById(recordId);
        if (record == null || !Objects.equals(record.getTableId(), tableId)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }

        Map<String, Object> existingData = record.getData();
        if (existingData == null) {
            existingData = new HashMap<>();
        }
        existingData.putAll(data);

        List<SmartTableField> fields = fieldMapper.selectByTableId(record.getTableId());
        String now = java.time.LocalDateTime.now().toString();
        for (SmartTableField f : fields) {
            if ("modified_time".equals(f.getFieldType())) {
                existingData.put(f.getFieldKey(), now);
            }
        }

        record.setData(existingData);
        recordMapper.updateById(record);
        formulaService.recalculateRecord(record.getTableId(), record);
        recordMapper.updateById(record);
        return record;
    }

    @Override
    public void deleteRecord(Long tableId, Long recordId) {
        SmartTableRecord existing = recordMapper.selectById(recordId);
        if (existing == null || !Objects.equals(existing.getTableId(), tableId)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        recordMapper.deleteById(recordId);
    }

    @Override
    @Transactional
    public void deleteRecords(Long tableId, List<Long> recordIds) {
        if (recordIds == null || recordIds.isEmpty()) return;
        // 批量查询验证，避免 N+1
        List<SmartTableRecord> existingRecords = recordMapper.selectBatchIds(recordIds);
        for (SmartTableRecord existing : existingRecords) {
            if (!Objects.equals(existing.getTableId(), tableId)) {
                throw new BusinessException(ResultCode.NOT_FOUND);
            }
        }
        if (existingRecords.size() != recordIds.size()) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        recordMapper.deleteBatchIds(recordIds);
    }

    // ==================== 完整数据 ====================

    @Override
    public Map<String, Object> getTableFullData(Long tableId) {
        Map<String, Object> result = new HashMap<>();

        SmartTable table = tableMapper.selectById(tableId);
        if (table == null) {
            return null;
        }

        result.put("table", table);
        result.put("fields", fieldMapper.selectByTableId(tableId));
        result.put("views", viewMapper.selectByTableId(tableId));
        result.put("records", recordMapper.selectByTableId(tableId));
        result.put("recordCount", recordMapper.countByTableId(tableId));

        return result;
    }
}
