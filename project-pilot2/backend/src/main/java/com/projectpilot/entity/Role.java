package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色实体
 */
@Data
@TableName(value = "roles", autoResultMap = true)
public class Role {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String description;

    private String permissionType;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> permissions;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
