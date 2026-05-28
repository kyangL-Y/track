package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@TableName(value = "smart_table_views", autoResultMap = true)
public class SmartTableView {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tableId;

    private String name;

    /**
     * 视图类型：
     * - grid: 表格视图
     * - kanban: 看板视图
     * - form: 表单视图
     * - gallery: 画廊视图
     * - calendar: 日历视图
     */
    private String viewType;

    /**
     * 视图配置，JSON格式
     * 示例：
     * {
     *   "filters": [{"field": "field_1", "operator": "eq", "value": "xxx"}],
     *   "sorts": [{"field": "field_2", "order": "asc"}],
     *   "hiddenFields": ["field_3"],
     *   "groupBy": "field_4",  // 看板分组字段
     *   "rowHeight": "medium"  // short, medium, tall
     * }
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> config;

    private Integer sortOrder;

    private Integer isDefault;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
