package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("ai_commands")
public class AiCommand {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("command")
    private String command; // /expand /summarize /translate /rewrite /generate /extract-tasks

    @TableField("description")
    private String description;

    @TableField("prompt_template")
    private String promptTemplate;

    @TableField("enabled")
    private Boolean enabled;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}