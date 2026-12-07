package com.linzhou.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.linzhou.mall.dao.entity.OrderItem;
import com.linzhou.mall.dao.entity.Orders;
import com.linzhou.mall.dao.entity.Product;
import com.linzhou.mall.dao.entity.User;
import com.linzhou.mall.dao.mapper.OrderItemMapper;
import com.linzhou.mall.dao.mapper.OrdersMapper;
import com.linzhou.mall.dao.mapper.ProductMapper;
import com.linzhou.mall.dao.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 后台统计服务
 */
@Service
@RequiredArgsConstructor
public class StatService {

    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;

    public Map<String, Object> overview() {
        Map<String, Object> map = new HashMap<>();
        map.put("userCount", userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getRole, "USER")));
        map.put("productCount", productMapper.selectCount(null));
        map.put("orderCount", ordersMapper.selectCount(null));

        List<Orders> paidOrders = ordersMapper.selectList(Wrappers.<Orders>lambdaQuery()
                .in(Orders::getStatus, 1, 2, 3));
        BigDecimal sales = paidOrders.stream()
                .map(Orders::getPayAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        map.put("salesAmount", sales);

        LocalDate today = LocalDate.now();
        long todayOrders = ordersMapper.selectCount(Wrappers.<Orders>lambdaQuery()
                .ge(Orders::getCreateTime, today.atStartOfDay()));
        map.put("todayOrders", todayOrders);

        List<Map<String, Object>> statusCount = new ArrayList<>();
        for (int s = 0; s <= 4; s++) {
            Map<String, Object> item = new HashMap<>();
            item.put("status", s);
            item.put("count", ordersMapper.selectCount(Wrappers.<Orders>lambdaQuery().eq(Orders::getStatus, s)));
            statusCount.add(item);
        }
        map.put("statusCount", statusCount);

        // 热销商品 Top5（按销量）
        List<Product> hot = productMapper.selectList(Wrappers.<Product>lambdaQuery()
                .orderByDesc(Product::getSales).last("limit 5"));
        map.put("hotProducts", hot.stream().map(p -> {
            Map<String, Object> m = new HashMap<>();
            m.put("name", p.getName());
            m.put("sales", p.getSales());
            m.put("price", p.getPrice());
            return m;
        }).collect(Collectors.toList()));

        // 订单明细总数
        map.put("orderItemCount", orderItemMapper.selectCount(null));
        return map;
    }

    public List<Map<String, Object>> salesByCategory() {
        // 简版：按商品销量分组汇总
        List<Product> products = productMapper.selectList(null);
        Map<Long, Integer> counter = new HashMap<>();
        for (Product p : products) {
            counter.merge(p.getCategoryId(), p.getSales() == null ? 0 : p.getSales(), Integer::sum);
        }
        List<Map<String, Object>> list = new ArrayList<>();
        counter.forEach((k, v) -> {
            Map<String, Object> m = new HashMap<>();
            m.put("categoryId", k);
            m.put("sales", v);
            list.add(m);
        });
        return list;
    }
}