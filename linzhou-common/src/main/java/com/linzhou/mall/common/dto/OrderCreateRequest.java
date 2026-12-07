package com.linzhou.mall.common.dto;

import lombok.Data;

import java.util.List;

/** 创建订单请求 */
@Data
public class OrderCreateRequest {
    private Long addressId;
    private String remark;
    private List<Line> items;

    @Data
    public static class Line {
        private Long productId;
        private Integer quantity;
    }
}