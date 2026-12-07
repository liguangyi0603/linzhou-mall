package com.linzhou.mall.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.linzhou.mall.common.exception.BusinessException;
import com.linzhou.mall.common.result.ResultCode;
import com.linzhou.mall.dao.entity.Product;
import com.linzhou.mall.dao.entity.ProductImage;
import com.linzhou.mall.dao.mapper.ProductImageMapper;
import com.linzhou.mall.dao.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 商品服务
 */
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductMapper productMapper;
    private final ProductImageMapper productImageMapper;

    /** 前台分页：仅上架商品 */
    public IPage<Product> page(long pageNum, long pageSize, Long categoryId, String keyword, String sort) {
        var wrapper = Wrappers.<Product>lambdaQuery().eq(Product::getStatus, 1);
        if (categoryId != null) {
            wrapper.eq(Product::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Product::getName, keyword).or().like(Product::getSubtitle, keyword));
        }
        applySort(wrapper, sort);
        return productMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    /** 后台分页：含下架商品 */
    public IPage<Product> adminPage(long pageNum, long pageSize, Long categoryId, String keyword, Integer status) {
        var wrapper = Wrappers.<Product>lambdaQuery();
        if (categoryId != null) {
            wrapper.eq(Product::getCategoryId, categoryId);
        }
        if (status != null) {
            wrapper.eq(Product::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Product::getName, keyword);
        }
        wrapper.orderByDesc(Product::getId);
        return productMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    private void applySort(com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Product> wrapper, String sort) {
        if ("priceAsc".equals(sort)) {
            wrapper.orderByAsc(Product::getPrice);
        } else if ("priceDesc".equals(sort)) {
            wrapper.orderByDesc(Product::getPrice);
        } else if ("new".equals(sort)) {
            wrapper.orderByDesc(Product::getCreateTime);
        } else {
            wrapper.orderByDesc(Product::getSales);
        }
    }

    public Product detail(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return product;
    }

    public List<ProductImage> images(Long productId) {
        return productImageMapper.selectList(Wrappers.<ProductImage>lambdaQuery()
                .eq(ProductImage::getProductId, productId)
                .orderByAsc(ProductImage::getSort));
    }

    public List<Product> recommend(int limit) {
        return productMapper.selectList(Wrappers.<Product>lambdaQuery()
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getSales)
                .last("limit " + limit));
    }

    public Product save(Product product) {
        if (product.getSales() == null) {
            product.setSales(0);
        }
        if (product.getStatus() == null) {
            product.setStatus(1);
        }
        productMapper.insert(product);
        return product;
    }

    public Product update(Long id, Product product) {
        product.setId(id);
        productMapper.updateById(product);
        return productMapper.selectById(id);
    }

    /** 上下架 */
    public void changeStatus(Long id, Integer status) {
        Product p = new Product();
        p.setId(id);
        p.setStatus(status);
        productMapper.updateById(p);
    }

    public void delete(Long id) {
        productMapper.deleteById(id);
    }
}