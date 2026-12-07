package com.linzhou.mall.common.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 购物车行视图 */
@Data
public class CartVO {
    private Long id;
    private Long productId;
    private String name;
    private String cover;
    private String unit;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal subtotal;
    private Integer stock;
}