package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@TableName(value = "banners", autoResultMap = true)
public class Banner {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String message;

    private String level;

    private String position;

    /** 0-草稿 1-已发布 2-已下线 */
    private Integer status;

    @TableField("audience_type")
    private String audienceType;

    @TableField(value = "audience_config", typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> audienceConfig;

    private LocalDateTime startAt;

    private LocalDateTime endAt;

    private Integer priority;

    private Boolean closable;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
