package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("smart_table_field_relations")
public class SmartTableFieldRelation {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("source_table_id")
    private Long sourceTableId;

    @TableField("source_field_id")
    private Long sourceFieldId;

    @TableField("target_table_id")
    private Long targetTableId;

    @TableField("target_field_id")
    private Long targetFieldId;

    @TableField("relation_type")
    private String relationType; // one_to_one, one_to_many, many_to_many

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}