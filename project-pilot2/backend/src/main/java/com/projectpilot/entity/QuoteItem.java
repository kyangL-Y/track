package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 报价项实体
 */
@Data
@TableName("quote_items")
public class QuoteItem {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long quoteId;

    private Long productId;

    private String sku;

    private String name;

    private Integer quantity;

    private BigDecimal price;

    private BigDecimal total;

    private BigDecimal discountAmount;

    private BigDecimal taxAmount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
