package com.linzhou.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.linzhou.mall.common.dto.ReviewRequest;
import com.linzhou.mall.dao.entity.Review;
import com.linzhou.mall.dao.entity.User;
import com.linzhou.mall.dao.mapper.ReviewMapper;
import com.linzhou.mall.dao.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 商品评价服务
 */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewMapper reviewMapper;
    private final UserMapper userMapper;

    public List<Map<String, Object>> listByProduct(Long productId) {
        List<Review> list = reviewMapper.selectList(Wrappers.<Review>lambdaQuery()
                .eq(Review::getProductId, productId)
                .orderByDesc(Review::getId));
        if (list.isEmpty()) {
            return List.of();
        }
        List<Long> uids = list.stream().map(Review::getUserId).distinct().collect(Collectors.toList());
        Map<Long, User> users = userMapper.selectBatchIds(uids).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return list.stream().map(r -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", r.getId());
            m.put("rating", r.getRating());
            m.put("content", r.getContent());
            m.put("spec", r.getSpec());
            m.put("reply", r.getReply());
            m.put("images", r.getImages());
            m.put("createTime", r.getCreateTime());
            User u = users.get(r.getUserId());
            m.put("nickname", u == null ? "匿名用户" : u.getNickname());
            return m;
        }).collect(Collectors.toList());
    }

    public void add(Long userId, ReviewRequest req) {
        Review review = new Review();
        review.setProductId(req.getProductId());
        review.setUserId(userId);
        review.setOrderId(req.getOrderId());
        review.setRating(req.getRating() == null ? 5 : req.getRating());
        review.setContent(req.getContent());
        reviewMapper.insert(review);
    }
}