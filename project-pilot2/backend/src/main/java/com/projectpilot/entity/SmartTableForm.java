package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@TableName(value = "smart_table_forms", autoResultMap = true)
public class SmartTableForm {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tableId;

    private String name;

    private String token;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<Map<String, Object>> fields;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> settings;

    private Integer enabled;

    private LocalDateTime expiresAt;

    private Integer maxResponses;

    private Integer responseCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
