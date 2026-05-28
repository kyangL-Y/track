package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 客户/联系人实体
 */
@Data
@TableName(value = "persons", autoResultMap = true)
public class Person {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> emails;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> contactNumbers;

    private String jobTitle;

    private Long organizationId;

    private Long userId;

    private String uniqueId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
