package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("crdt_operations")
public class CrdtOperation {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("entity_type")
    private String entityType;

    @TableField("entity_id")
    private Long entityId;

    @TableField("operation_id")
    private String operationId; // CRDT操作ID

    @TableField("operation_type")
    private String operationType;

    @TableField(value = "operation_data", typeHandler = JacksonTypeHandler.class)
    private Object operationData;

    @TableField("timestamp")
    private Long timestamp; // 逻辑时间戳

    @TableField("author_id")
    private Long authorId;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}