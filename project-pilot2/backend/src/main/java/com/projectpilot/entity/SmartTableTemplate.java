package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@TableName(value = "smart_table_templates", autoResultMap = true)
public class SmartTableTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String icon;

    private String description;

    private String category;

    /**
     * 字段定义 JSON
     * [{"name":"标题","fieldType":"text","options":null}, ...]
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<Map<String, Object>> fields;

    /**
     * 视图定义 JSON
     * [{"name":"表格视图","viewType":"grid","config":{}}, ...]
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<Map<String, Object>> views;

    /**
     * 示例数据 JSON
     * [{"field_title":"示例1","field_status":"todo"}, ...]
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<Map<String, Object>> sampleRecords;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
