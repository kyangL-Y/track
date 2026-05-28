package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档操作日志实体
 */
@Data
@TableName("kb_document_logs")
public class KbDocumentLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long documentId;

    private Long spaceId;

    private Long userId;

    /**
     * 操作类型：create=创建，update=更新，delete=删除，restore=恢复
     */
    private String action;

    private String comment;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
