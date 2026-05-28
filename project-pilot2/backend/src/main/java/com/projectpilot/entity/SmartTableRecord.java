package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@TableName(value = "smart_table_records", autoResultMap = true)
public class SmartTableRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tableId;

    /**
     * 记录数据，JSON格式
     * 示例：
     * {
     *   "field_1": "文本内容",
     *   "field_2": 123.45,
     *   "field_3": ["option_1", "option_2"],
     *   "field_4": "2024-01-15",
     *   "field_5": [1, 2]  // 人员ID列表
     * }
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> data;

    private Long createdBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
