package com.linzhou.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.linzhou.mall.dao.entity.Banner;
import com.linzhou.mall.dao.entity.Category;
import com.linzhou.mall.dao.mapper.BannerMapper;
import com.linzhou.mall.dao.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 分类与轮播服务
 */
@Service
@RequiredArgsConstructor
public class CatalogService {

    private final CategoryMapper categoryMapper;
    private final BannerMapper bannerMapper;

    public List<Category> categories() {
        return categoryMapper.selectList(Wrappers.<Category>lambdaQuery().orderByAsc(Category::getSort));
    }

    public List<Banner> banners() {
        return bannerMapper.selectList(Wrappers.<Banner>lambdaQuery()
                .eq(Banner::getStatus, 1)
                .orderByAsc(Banner::getSort));
    }
}