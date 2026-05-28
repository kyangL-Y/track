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
 * BaseHub 单元格值实体。
 */
@Data
@TableName("bh_record_cells")
public class BaseHubRecordCell {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long baseId;

    private Long tableId;

    private Long recordId;

    private Long fieldId;

    private String valueText;

    private String valueJson;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
