package com.campus.marketplace.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.marketplace.entity.ProductCategory;
import com.campus.marketplace.mapper.ProductCategoryMapper;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CategoryService {

    private final ProductCategoryMapper categoryMapper;

    public CategoryService(ProductCategoryMapper categoryMapper) { this.categoryMapper = categoryMapper; }

    public List<Map<String, Object>> list() {
        return categoryMapper.selectList(new LambdaQueryWrapper<ProductCategory>()
                        .eq(ProductCategory::getStatus, "active")
                        .orderByAsc(ProductCategory::getSortOrder))
                .stream().map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("categoryId", c.getCategoryId());
                    m.put("parentId", c.getParentId());
                    m.put("name", c.getName());
                    return m;
                }).toList();
    }
}
