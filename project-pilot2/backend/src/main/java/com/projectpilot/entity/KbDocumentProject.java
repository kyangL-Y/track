package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档项目关联实体
 */
@Data
@TableName("kb_document_projects")
public class KbDocumentProject {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long documentId;

    private Long projectId;

    /**
     * 关联类型：reference=参考，template=模板，case_study=案例研究，lesson_learned=经验教训
     */
    private String relationType;

    private String description;

    private Long createdBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
