package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档关注实体
 */
@Data
@TableName("kb_document_follows")
public class KbDocumentFollow {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long documentId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
