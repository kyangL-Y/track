package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档模板实体
 * 支持快速创建标准文档
 */
@Data
@TableName("kb_document_templates")
public class KbDocumentTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 模板名称
     */
    private String name;

    /**
     * 模板描述
     */
    private String description;

    /**
     * 模板分类（需求文档、技术方案、会议纪要等）
     */
    private String category;

    /**
     * 模板内容
     */
    private String content;

    /**
     * 图标
     */
    private String icon;

    /**
     * 是否公开
     */
    private Boolean isPublic;

    /**
     * 创建人ID
     */
    private Long creatorId;

    /**
     * 使用次数
     */
    private Integer usageCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
