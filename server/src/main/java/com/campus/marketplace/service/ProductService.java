package com.campus.marketplace.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.marketplace.common.BizException;
import com.campus.marketplace.dto.ProductDto;
import com.campus.marketplace.entity.*;
import com.campus.marketplace.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final ProductMapper productMapper;
    private final ProductImageMapper imageMapper;
    private final FavoriteMapper favoriteMapper;
    private final ProductCategoryMapper categoryMapper;
    private final SysUserMapper userMapper;

    public ProductService(ProductMapper productMapper, ProductImageMapper imageMapper,
                          FavoriteMapper favoriteMapper, ProductCategoryMapper categoryMapper,
                          SysUserMapper userMapper) {
        this.productMapper = productMapper;
        this.imageMapper = imageMapper;
        this.favoriteMapper = favoriteMapper;
        this.categoryMapper = categoryMapper;
        this.userMapper = userMapper;
    }

    public Map<String, Object> page(ProductDto.PageReq req) {
        int page = req.page() == null || req.page() < 1 ? 1 : req.page();
        int size = req.size() == null || req.size() < 1 || req.size() > 100 ? 20 : req.size();
        LambdaQueryWrapper<Product> qw = new LambdaQueryWrapper<Product>()
                .eq(Product::getIsDeleted, 0)
                .eq(Product::getStatus, "on_sale");
        if (req.categoryId() != null) qw.eq(Product::getCategoryId, req.categoryId());
        if (req.conditionLevel() != null && !req.conditionLevel().isBlank())
            qw.eq(Product::getConditionLevel, req.conditionLevel());
        if (req.minPrice() != null) qw.ge(Product::getPrice, req.minPrice());
        if (req.maxPrice() != null) qw.le(Product::getPrice, req.maxPrice());
        switch (req.sort() == null ? "latest" : req.sort()) {
            case "price_asc" -> qw.orderByAsc(Product::getPrice);
            case "price_desc" -> qw.orderByDesc(Product::getPrice);
            default -> qw.orderByDesc(Product::getPublishedAt);
        }
        IPage<Product> result = productMapper.selectPage(new Page<>(page, size), qw);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", result.getTotal());
        m.put("records", result.getRecords().stream().map(this::toVo).toList());
        return m;
    }

    /** 关键词检索：先用 LIKE 过滤（ngram 全文索引在短文本上易过度命中，故以 LIKE 保证准确性） */
    public List<Map<String, Object>> search(String keyword) {
        if (keyword == null || keyword.isBlank()) return List.of();
        LambdaQueryWrapper<Product> qw = new LambdaQueryWrapper<Product>()
                .eq(Product::getIsDeleted, 0)
                .eq(Product::getStatus, "on_sale")
                .and(w -> w.like(Product::getTitle, keyword).or().like(Product::getDescription, keyword))
                .orderByDesc(Product::getPublishedAt)
                .last("LIMIT 50");
        return productMapper.selectList(qw).stream().map(this::toVo).toList();
    }

    @Transactional
    public Map<String, Object> detail(Long productId) {
        Product p = productMapper.selectById(productId);
        if (p == null || p.getIsDeleted() == 1) throw BizException.notFound("商品不存在或已删除");
        Product patch = new Product();
        patch.setProductId(productId);
        patch.setViewCount((p.getViewCount() == null ? 0 : p.getViewCount()) + 1);
        productMapper.updateById(patch);
        Map<String, Object> vo = toVo(p);
        vo.put("description", p.getDescription());
        vo.put("images", imageMapper.selectList(new LambdaQueryWrapper<ProductImage>()
                .eq(ProductImage::getProductId, productId).orderByAsc(ProductImage::getSortOrder))
                .stream().map(ProductImage::getImageUrl).toList());
        return vo;
    }

    @Transactional
    public Map<String, Object> create(Long sellerId, ProductDto.SaveReq req) {
        Product p = new Product();
        p.setSellerId(sellerId);
        p.setCategoryId(req.categoryId());
        p.setTitle(req.title());
        p.setDescription(req.description());
        p.setPrice(req.price());
        p.setOriginalPrice(req.originalPrice());
        p.setConditionLevel(req.conditionLevel());
        p.setStatus("on_sale");
        p.setViewCount(0);
        p.setIsDeleted(0);
        p.setPublishedAt(LocalDateTime.now());
        productMapper.insert(p);
        saveImages(p.getProductId(), req.images());
        return toVo(p);
    }

    @Transactional
    public Map<String, Object> update(Long userId, Long productId, ProductDto.SaveReq req) {
        Product p = requireOwned(userId, productId);
        if ("sold".equals(p.getStatus())) throw BizException.of("已成交商品不可编辑");
        Product patch = new Product();
        patch.setProductId(productId);
        patch.setCategoryId(req.categoryId());
        patch.setTitle(req.title());
        patch.setDescription(req.description());
        patch.setPrice(req.price());
        patch.setOriginalPrice(req.originalPrice());
        patch.setConditionLevel(req.conditionLevel());
        productMapper.updateById(patch);
        if (req.images() != null) {
            imageMapper.delete(new LambdaQueryWrapper<ProductImage>().eq(ProductImage::getProductId, productId));
            saveImages(productId, req.images());
        }
        return toVo(productMapper.selectById(productId));
    }

    public void changeStatus(Long userId, Long productId, String target) {
        Product p = requireOwned(userId, productId);
        if ("sold".equals(p.getStatus())) throw BizException.of("已成交商品不可上下架");
        Product patch = new Product();
        patch.setProductId(productId);
        patch.setStatus(target);
        productMapper.updateById(patch);
    }

    public void softDelete(Long userId, Long productId) {
        requireOwned(userId, productId);
        Product patch = new Product();
        patch.setProductId(productId);
        patch.setIsDeleted(1);
        patch.setStatus("off_shelf");
        productMapper.updateById(patch);
    }

    public Map<String, Object> toggleFavorite(Long userId, Long productId) {
        Product p = productMapper.selectById(productId);
        if (p == null || p.getIsDeleted() == 1) throw BizException.notFound("商品不存在或已删除");
        Favorite exist = favoriteMapper.selectOne(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId).eq(Favorite::getProductId, productId));
        boolean favorited;
        if (exist == null) {
            Favorite f = new Favorite();
            f.setUserId(userId);
            f.setProductId(productId);
            favoriteMapper.insert(f);
            favorited = true;
        } else {
            favoriteMapper.deleteById(exist.getFavoriteId());
            favorited = false;
        }
        return Map.of("favorited", favorited);
    }

    private Product requireOwned(Long userId, Long productId) {
        Product p = productMapper.selectById(productId);
        if (p == null || p.getIsDeleted() == 1) throw BizException.notFound("商品不存在或已删除");
        if (!p.getSellerId().equals(userId)) throw BizException.forbidden("只能操作自己发布的商品");
        return p;
    }

    private void saveImages(Long productId, List<String> images) {
        if (images == null) return;
        int i = 0;
        for (String url : images) {
            if (url == null || url.isBlank()) continue;
            ProductImage img = new ProductImage();
            img.setProductId(productId);
            img.setImageUrl(url);
            img.setSortOrder(i++);
            imageMapper.insert(img);
        }
    }

    private Map<String, Object> toVo(Product p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("productId", p.getProductId());
        m.put("title", p.getTitle());
        m.put("price", p.getPrice());
        m.put("originalPrice", p.getOriginalPrice());
        m.put("conditionLevel", p.getConditionLevel());
        m.put("status", p.getStatus());
        m.put("viewCount", p.getViewCount());
        m.put("publishedAt", p.getPublishedAt());
        m.put("sellerId", p.getSellerId());
        ProductCategory c = categoryMapper.selectById(p.getCategoryId());
        m.put("categoryName", c == null ? null : c.getName());
        SysUser s = userMapper.selectById(p.getSellerId());
        if (s != null) {
            m.put("sellerName", s.getNickname());
            m.put("sellerCredit", s.getCreditScore());
        }
        return m;
    }
}
