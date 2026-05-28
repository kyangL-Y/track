package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 活动实体
 */
@Data
@TableName(value = "activities", autoResultMap = true)
public class Activity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    /**
     * 活动类型: call, meeting, lunch, task, deadline
     */
    private String type;

    private String comment;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> additional;

    private LocalDateTime scheduleFrom;

    private LocalDateTime scheduleTo;

    private Boolean isDone;

    private String location;

    private Long userId;

    private Long leadId;

    private Long personId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
