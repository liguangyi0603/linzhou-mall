package com.linzhou.mall.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.linzhou.mall.common.dto.OrderCreateRequest;
import com.linzhou.mall.common.entityless.OrderItemView;
import com.linzhou.mall.common.exception.BusinessException;
import com.linzhou.mall.common.result.ResultCode;
import com.linzhou.mall.common.vo.OrderVO;
import com.linzhou.mall.dao.entity.Address;
import com.linzhou.mall.dao.entity.OrderItem;
import com.linzhou.mall.dao.entity.Orders;
import com.linzhou.mall.dao.entity.Payment;
import com.linzhou.mall.dao.entity.Product;
import com.linzhou.mall.dao.mapper.AddressMapper;
import com.linzhou.mall.dao.mapper.OrderItemMapper;
import com.linzhou.mall.dao.mapper.OrdersMapper;
import com.linzhou.mall.dao.mapper.PaymentMapper;
import com.linzhou.mall.dao.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单服务：下单、支付、取消、后台管理
 */
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final AddressMapper addressMapper;
    private final PaymentMapper paymentMapper;
    private final CartService cartService;

    private static final BigDecimal FREE_FREIGHT_LIMIT = new BigDecimal("99.00");
    private static final BigDecimal FREIGHT = new BigDecimal("8.00");

    @Transactional
    public OrderVO create(Long userId, OrderCreateRequest req) {
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new BusinessException("请选择要购买的商品");
        }
        Address address = addressMapper.selectById(req.getAddressId());
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException("请选择有效的收货地址");
        }

        List<Long> pids = req.getItems().stream().map(OrderCreateRequest.Line::getProductId).distinct().collect(Collectors.toList());
        Map<Long, Product> productMap = productMapper.selectBatchIds(pids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        Orders order = new Orders();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setStatus(0);
        order.setReceiver(address.getReceiver());
        order.setPhone(address.getPhone());
        order.setAddressDetail(buildAddress(address));
        order.setRemark(req.getRemark() == null ? "" : req.getRemark());

        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> items = new ArrayList<>();
        for (OrderCreateRequest.Line line : req.getItems()) {
            Product p = productMap.get(line.getProductId());
            if (p == null || p.getStatus() == null || p.getStatus() == 0) {
                throw new BusinessException("商品不存在或已下架");
            }
            int qty = line.getQuantity() == null || line.getQuantity() < 1 ? 1 : line.getQuantity();
            // 乐观扣减库存：stock >= qty 才扣
            int updated = productMapper.update(null, Wrappers.<Product>lambdaUpdate()
                    .setSql("stock = stock - " + qty)
                    .setSql("sales = sales + " + qty)
                    .eq(Product::getId, p.getId())
                    .ge(Product::getStock, qty));
            if (updated == 0) {
                throw new BusinessException("「" + p.getName() + "」库存不足");
            }
            BigDecimal subtotal = p.getPrice().multiply(BigDecimal.valueOf(qty));
            total = total.add(subtotal);

            OrderItem item = new OrderItem();
            item.setProductId(p.getId());
            item.setProductName(p.getName());
            item.setProductCover(p.getCover());
            item.setPrice(p.getPrice());
            item.setQuantity(qty);
            item.setSubtotal(subtotal);
            items.add(item);
        }

        BigDecimal freight = total.compareTo(FREE_FREIGHT_LIMIT) >= 0 ? BigDecimal.ZERO : FREIGHT;
        order.setTotalAmount(total);
        order.setFreight(freight);
        order.setPayAmount(total.add(freight));
        ordersMapper.insert(order);

        for (OrderItem item : items) {
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
        }
        // 下单成功后从购物车移除已购买商品
        cartService.removeByProducts(userId, pids);
        return toVO(order, items);
    }

    public IPage<OrderVO> pageForUser(Long userId, long pageNum, long pageSize, Integer status) {
        LambdaQueryWrapper<Orders> wrapper = Wrappers.<Orders>lambdaQuery().eq(Orders::getUserId, userId);
        if (status != null) {
            wrapper.eq(Orders::getStatus, status);
        }
        wrapper.orderByDesc(Orders::getId);
        IPage<Orders> page = ordersMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return page.convert(this::withItems);
    }

    public IPage<OrderVO> pageForAdmin(long pageNum, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<Orders> wrapper = Wrappers.<Orders>lambdaQuery();
        if (status != null) {
            wrapper.eq(Orders::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Orders::getOrderNo, keyword).or().like(Orders::getReceiver, keyword));
        }
        wrapper.orderByDesc(Orders::getId);
        IPage<Orders> page = ordersMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return page.convert(this::withItems);
    }

    public OrderVO detail(Long userId, Long orderId, boolean admin) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null || (!admin && !order.getUserId().equals(userId))) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return withItems(order);
    }

    @Transactional
    public void cancel(Long userId, Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (order.getStatus() != 0) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ERROR);
        }
        order.setStatus(4);
        ordersMapper.updateById(order);
        // 归还库存
        for (OrderItem item : items(orderId)) {
            productMapper.update(null, Wrappers.<Product>lambdaUpdate()
                    .setSql("stock = stock + " + item.getQuantity())
                    .setSql("sales = GREATEST(sales - " + item.getQuantity() + ", 0)")
                    .eq(Product::getId, item.getProductId()));
        }
    }

    @Transactional
    public void pay(Long userId, Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (order.getStatus() != 0) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ERROR);
        }
        order.setStatus(1);
        order.setPayTime(LocalDateTime.now());
        ordersMapper.updateById(order);

        Payment payment = new Payment();
        payment.setOrderNo(order.getOrderNo());
        payment.setPayNo("PAY" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999));
        payment.setAmount(order.getPayAmount());
        payment.setPayType("MOCK");
        payment.setStatus(1);
        payment.setPayTime(LocalDateTime.now());
        paymentMapper.insert(payment);
    }

    /** 后台发货 1 -> 2 */
    public void ship(Long orderId) {
        updateStatus(orderId, 1, 2);
    }

    /** 确认收货 2 -> 3 */
    public void complete(Long orderId) {
        updateStatus(orderId, 2, 3);
    }

    private void updateStatus(Long orderId, int expect, int target) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (order.getStatus() != expect) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ERROR);
        }
        order.setStatus(target);
        ordersMapper.updateById(order);
    }

    public List<OrderItem> items(Long orderId) {
        return orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery().eq(OrderItem::getOrderId, orderId));
    }

    private OrderVO withItems(Orders order) {
        return toVO(order, items(order.getId()));
    }

    private OrderVO toVO(Orders order, List<OrderItem> itemList) {
        OrderVO vo = new OrderVO();
        BeanUtils.copyProperties(order, vo);
        List<OrderItemView> views = itemList.stream().map(i -> {
            OrderItemView v = new OrderItemView();
            BeanUtils.copyProperties(i, v);
            return v;
        }).collect(Collectors.toList());
        vo.setItems(views);
        return vo;
    }

    private String buildAddress(Address a) {
        return (a.getProvince() == null ? "" : a.getProvince())
                + (a.getCity() == null ? "" : a.getCity())
                + (a.getDistrict() == null ? "" : a.getDistrict())
                + (a.getDetail() == null ? "" : a.getDetail());
    }

    private String generateOrderNo() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}