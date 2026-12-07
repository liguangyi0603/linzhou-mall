package com.linzhou.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.linzhou.mall.dao.entity.Favorite;
import com.linzhou.mall.dao.entity.Product;
import com.linzhou.mall.dao.mapper.FavoriteMapper;
import com.linzhou.mall.dao.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 收藏服务
 */
@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final ProductMapper productMapper;

    /** 收藏/取消收藏，返回 true 表示当前已收藏 */
    public boolean toggle(Long userId, Long productId) {
        Favorite exist = favoriteMapper.selectOne(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getProductId, productId));
        if (exist != null) {
            favoriteMapper.deleteById(exist.getId());
            return false;
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setProductId(productId);
        favoriteMapper.insert(favorite);
        return true;
    }

    public List<Product> list(Long userId) {
        List<Favorite> favorites = favoriteMapper.selectList(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .orderByDesc(Favorite::getId));
        if (favorites.isEmpty()) {
            return List.of();
        }
        List<Long> pids = favorites.stream().map(Favorite::getProductId).collect(Collectors.toList());
        Map<Long, Product> map = productMapper.selectBatchIds(pids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        return pids.stream().map(map::get).filter(p -> p != null).collect(Collectors.toList());
    }

    public boolean isFavorite(Long userId, Long productId) {
        return favoriteMapper.selectCount(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getProductId, productId)) > 0;
    }
}