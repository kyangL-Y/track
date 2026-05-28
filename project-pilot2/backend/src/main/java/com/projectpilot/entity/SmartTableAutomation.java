package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@TableName(value = "smart_table_automations", autoResultMap = true)
public class SmartTableAutomation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tableId;

    private String name;

    private String description;

    /**
     * 触发器类型：record_created, record_updated, field_changed, scheduled, button
     */
    private String triggerType;

    /**
     * 触发器配置
     * record_created: {}
     * record_updated: {}
     * field_changed: {"fieldKey": "field_status", "fromValue": "todo", "toValue": "done"}
     * scheduled: {"cron": "0 0 9 * * ?"}
     * button: {"buttonLabel": "执行"}
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> triggerConfig;

    /**
     * 条件配置 (可选)
     * {"field": "field_status", "operator": "equals", "value": "done"}
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> conditionConfig;

    /**
     * 动作类型：update_record, create_record, send_notification, call_ai, webhook
     */
    private String actionType;

    /**
     * 动作配置
     * update_record: {"fieldKey": "field_status", "value": "done"}
     * create_record: {"tableId": 123, "data": {...}}
     * send_notification: {"type": "email", "to": "...", "template": "..."}
     * call_ai: {"prompt": "...", "targetField": "field_summary"}
     * webhook: {"url": "...", "method": "POST"}
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> actionConfig;

    private Boolean enabled;

    private Integer executionCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
