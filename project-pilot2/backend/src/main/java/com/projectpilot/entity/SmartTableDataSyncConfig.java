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

@Data
@TableName(value = "smart_table_data_sync_configs", autoResultMap = true)
public class SmartTableDataSyncConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tableId;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> enabledSources;

    /**
     * 1=开启自动更新, 0=关闭自动更新
     */
    private Integer autoUpdate;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
