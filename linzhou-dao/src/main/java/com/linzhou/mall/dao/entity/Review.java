package com.linzhou.mall.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * review 表实体
 */
@Data
@TableName("review")
public class Review {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long productId;

    private Long userId;

    private Long orderId;

    private Integer rating;

    private String content;

    /** 购买规格，如 250g / 5斤装 */
    private String spec;

    /** 商家回复 */
    private String reply;

    /** 买家晒图，逗号分隔 */
    private String images;

    private LocalDateTime createTime;
}
