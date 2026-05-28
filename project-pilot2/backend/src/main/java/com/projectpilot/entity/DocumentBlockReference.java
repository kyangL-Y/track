package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("document_block_references")
public class DocumentBlockReference {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("source_block_id")
    private Long sourceBlockId;

    @TableField("target_block_id")
    private Long targetBlockId;

    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private Long createdBy;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}