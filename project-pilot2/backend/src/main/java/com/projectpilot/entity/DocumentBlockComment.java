package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("document_block_comments")
public class DocumentBlockComment {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("block_id")
    private Long blockId;

    @TableField("parent_id")
    private Long parentId;

    @TableField("content")
    private String content;

    @TableField(value = "mentions", typeHandler = JacksonTypeHandler.class)
    private List<Long> mentions;

    @TableField("created_by")
    private Long createdBy;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;
}