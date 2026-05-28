package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * BaseHub 字段实体。
 */
@Data
@TableName("bh_fields")
public class BaseHubField {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long baseId;

    private Long tableId;

    private String name;

    private String fieldKey;

    private String fieldType;

    private String configJson;

    private Integer required;

    private Integer isPrimaryField;

    private String description;

    private Integer orderIndex;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
