package com.linzhou.mall.common.dto;

import lombok.Data;

/** 评价请求 */
@Data
public class ReviewRequest {
    private Long productId;
    private Long orderId;
    private Integer rating;
    private String content;
}