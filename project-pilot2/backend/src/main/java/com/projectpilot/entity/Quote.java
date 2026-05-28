package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 报价实体
 */
@Data
@TableName(value = "quotes", autoResultMap = true)
public class Quote {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String subject;

    private String description;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, String> billingAddress;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, String> shippingAddress;

    private BigDecimal discountPercent;

    private BigDecimal discountAmount;

    private BigDecimal taxAmount;

    private BigDecimal adjustmentAmount;

    private BigDecimal subTotal;

    private BigDecimal grandTotal;

    private LocalDateTime expiredAt;

    private Long personId;

    private Long userId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
