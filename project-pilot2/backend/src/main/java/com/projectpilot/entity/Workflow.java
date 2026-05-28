package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "workflows", autoResultMap = true)
public class Workflow {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String description;
    private String entityType;
    private String event;
    private String conditionType;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object conditions;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object actions;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
