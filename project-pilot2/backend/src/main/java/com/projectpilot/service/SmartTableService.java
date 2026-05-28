package com.projectpilot.service;

import com.projectpilot.entity.SmartTable;
import com.projectpilot.entity.SmartTableField;
import com.projectpilot.entity.SmartTableRecord;
import com.projectpilot.entity.SmartTableView;

import java.util.List;
import java.util.Map;

public interface SmartTableService {

    // ==================== 表格管理 ====================

    /**
     * 获取所有表格
     */
    List<SmartTable> getAllTables();

    /**
     * 根据ID获取表格
     */
    SmartTable getTableById(Long id);

    /**
     * 创建表格（自动创建默认字段和视图）
     */
    SmartTable createTable(SmartTable table, Long userId);

    /**
     * 更新表格
     */
    SmartTable updateTable(SmartTable table);

    /**
     * 删除表格
     */
    void deleteTable(Long id);

    // ==================== 字段管理 ====================

    /**
     * 获取表格的所有字段
     */
    List<SmartTableField> getFieldsByTableId(Long tableId);

    /**
     * 添加字段
     */
    SmartTableField addField(SmartTableField field);

    /**
     * 更新字段
     */
    SmartTableField updateField(SmartTableField field);

    /**
     * 删除字段
     */
    void deleteField(Long tableId, Long fieldId);

    /**
     * 调整字段顺序
     */
    void reorderFields(Long tableId, List<Long> fieldIds);

    // ==================== 视图管理 ====================

    /**
     * 获取表格的所有视图
     */
    List<SmartTableView> getViewsByTableId(Long tableId);

    /**
     * 获取视图详情
     */
    SmartTableView getViewById(Long viewId);

    /**
     * 创建视图
     */
    SmartTableView createView(SmartTableView view);

    /**
     * 更新视图
     */
    SmartTableView updateView(SmartTableView view);

    /**
     * 删除视图
     */
    void deleteView(Long tableId, Long viewId);

    // ==================== 记录管理 ====================

    /**
     * 获取表格的所有记录
     */
    List<SmartTableRecord> getRecordsByTableId(Long tableId);

    /**
     * 获取记录详情
     */
    SmartTableRecord getRecordById(Long recordId);

    /**
     * 创建记录
     */
    SmartTableRecord createRecord(Long tableId, Map<String, Object> data, Long userId);

    /**
     * 更新记录
     */
    SmartTableRecord updateRecord(Long tableId, Long recordId, Map<String, Object> data);

    /**
     * 删除记录
     */
    void deleteRecord(Long tableId, Long recordId);

    /**
     * 批量删除记录
     */
    void deleteRecords(Long tableId, List<Long> recordIds);

    // ==================== 完整数据 ====================

    /**
     * 获取表格完整数据（包含字段、视图、记录）
     */
    Map<String, Object> getTableFullData(Long tableId);
}
