package com.linzhou.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.linzhou.mall.common.exception.BusinessException;
import com.linzhou.mall.common.vo.CartVO;
import com.linzhou.mall.dao.entity.CartItem;
import com.linzhou.mall.dao.entity.Product;
import com.linzhou.mall.dao.mapper.CartItemMapper;
import com.linzhou.mall.dao.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 购物车服务
 */
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;

    public List<CartVO> list(Long userId) {
        List<CartItem> items = cartItemMapper.selectList(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId)
                .orderByDesc(CartItem::getId));
        if (items.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> pids = items.stream().map(CartItem::getProductId).distinct().collect(Collectors.toList());
        Map<Long, Product> productMap = productMapper.selectBatchIds(pids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<CartVO> result = new ArrayList<>();
        for (CartItem item : items) {
            Product p = productMap.get(item.getProductId());
            if (p == null) {
                continue;
            }
            CartVO vo = new CartVO();
            vo.setId(item.getId());
            vo.setProductId(p.getId());
            vo.setName(p.getName());
            vo.setCover(p.getCover());
            vo.setUnit(p.getUnit());
            vo.setPrice(p.getPrice());
            vo.setQuantity(item.getQuantity());
            vo.setStock(p.getStock());
            vo.setSubtotal(p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            result.add(vo);
        }
        return result;
    }

    public void add(Long userId, Long productId, Integer quantity) {
        int qty = quantity == null || quantity < 1 ? 1 : quantity;
        Product product = productMapper.selectById(productId);
        if (product == null || product.getStatus() == null || product.getStatus() == 0) {
            throw new BusinessException("商品不存在或已下架");
        }
        CartItem exist = cartItemMapper.selectOne(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getProductId, productId));
        int target = qty + (exist == null ? 0 : exist.getQuantity());
        if (target > product.getStock()) {
            throw new BusinessException("库存不足，当前仅剩 " + product.getStock() + " 件");
        }
        if (exist == null) {
            CartItem item = new CartItem();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setQuantity(qty);
            cartItemMapper.insert(item);
        } else {
            exist.setQuantity(target);
            cartItemMapper.updateById(exist);
        }
    }

    public void updateQuantity(Long userId, Long cartId, Integer quantity) {
        CartItem item = cartItemMapper.selectById(cartId);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BusinessException("购物车记录不存在");
        }
        if (quantity == null || quantity < 1) {
            throw new BusinessException("数量必须大于 0");
        }
        Product product = productMapper.selectById(item.getProductId());
        if (product != null && quantity > product.getStock()) {
            throw new BusinessException("库存不足，当前仅剩 " + product.getStock() + " 件");
        }
        item.setQuantity(quantity);
        cartItemMapper.updateById(item);
    }

    public void remove(Long userId, Long cartId) {
        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getId, cartId)
                .eq(CartItem::getUserId, userId));
    }

    public void removeByProducts(Long userId, List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return;
        }
        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId)
                .in(CartItem::getProductId, productIds));
    }

    public void clear(Long userId) {
        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery().eq(CartItem::getUserId, userId));
    }
}