package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("banner_dismissals")
public class BannerDismissal {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long bannerId;

    private Long userId;

    private LocalDateTime dismissedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
