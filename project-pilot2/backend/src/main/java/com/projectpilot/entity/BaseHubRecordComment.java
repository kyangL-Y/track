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
import java.util.List;

/**
 * BaseHub 记录评论实体。
 */
@Data
@TableName(value = "bh_record_comments", autoResultMap = true)
public class BaseHubRecordComment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long baseId;

    private Long tableId;

    private Long recordId;

    private Long parentId;

    private Long userId;

    private String content;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<Long> mentions;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String username;

    @TableField(exist = false)
    private String nickname;

    @TableField(exist = false)
    private String avatar;

    @TableField(exist = false)
    private Boolean read;

    @TableField(exist = false)
    private Boolean mentioned;
}
