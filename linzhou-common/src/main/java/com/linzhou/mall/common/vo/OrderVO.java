package com.linzhou.mall.common.vo;

import com.linzhou.mall.common.entityless.OrderItemView;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 订单视图（含明细） */
@Data
public class OrderVO {
    private Long id;
    private String orderNo;
    private BigDecimal totalAmount;
    private BigDecimal freight;
    private BigDecimal payAmount;
    private Integer status;
    private String receiver;
    private String phone;
    private String addressDetail;
    private String remark;
    private LocalDateTime payTime;
    private LocalDateTime createTime;
    private List<OrderItemView> items;
}