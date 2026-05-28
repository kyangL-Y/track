package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("smart_table_formula_cache")
public class SmartTableFormulaCache {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("table_id")
    private Long tableId;

    @TableField("record_id")
    private Long recordId;

    @TableField("field_id")
    private Long fieldId;

    @TableField("formula")
    private String formula;

    @TableField(value = "result", typeHandler = JacksonTypeHandler.class)
    private Object result;

    @TableField("error_message")
    private String errorMessage;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}