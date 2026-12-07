package com.linzhou.mall.common.entityless;

import lombok.Data;

import java.math.BigDecimal;

/** 订单明细视图（服务层组装用，不落库） */
@Data
public class OrderItemView {
    private Long productId;
    private String productName;
    private String productCover;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal subtotal;
}