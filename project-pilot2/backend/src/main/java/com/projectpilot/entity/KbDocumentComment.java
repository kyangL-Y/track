package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档评论实体
 * 支持行内评论、回复、@提及等协作功能
 */
@Data
@TableName("kb_document_comments")
public class KbDocumentComment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long documentId;

    /**
     * 父评论ID（用于回复功能）
     */
    private Long parentId;

    private Long userId;

    /**
     * 评论内容
     */
    private String content;

    /**
     * 引用的文档内容
     */
    private String quoteText;

    /**
     * 评论位置标记（行号、段落ID等）
     */
    private String position;

    /**
     * 评论状态：open=未解决，resolved=已解决
     */
    private String status;

    /**
     * @提及的用户ID列表（JSON格式）
     */
    private String mentions;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
