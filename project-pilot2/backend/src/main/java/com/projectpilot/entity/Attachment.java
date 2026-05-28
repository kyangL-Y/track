package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("attachments")
public class Attachment {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String fileName;
    private String cosKey;
    private Long fileSize;
    private String contentType;

    /** 关联实体类型: project, task, client, smart_table */
    private String entityType;
    private Long entityId;

    private Long uploadUserId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableLogic
    private Integer deleted;
}
