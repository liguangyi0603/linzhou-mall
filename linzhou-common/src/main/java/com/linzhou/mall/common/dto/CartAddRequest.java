package com.linzhou.mall.common.dto;

import lombok.Data;

/** 加入购物车请求 */
@Data
public class CartAddRequest {
    private Long productId;
    private Integer quantity;
}