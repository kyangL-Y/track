package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "ai_suggestions", autoResultMap = true)
public class AiSuggestion {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private String insights;

    private String risks;

    private String recommendations;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> sourceCases;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
