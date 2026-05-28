package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 客户沟通记录实体类
 */
@Data
@TableName("client_communications")
public class ClientCommunication {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long clientId;

    private LocalDateTime commTime;

    private String commMethod;

    private String summary;

    private String content;

    private Long followUpUserId;

    private Long projectId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;

    /**
     * 跟进人姓名 (非数据库字段)
     */
    @TableField(exist = false)
    private String followUpUserName;
}
