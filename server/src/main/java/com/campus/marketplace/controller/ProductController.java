package com.campus.marketplace.controller;

import com.campus.marketplace.common.Result;
import com.campus.marketplace.config.AuthContext;
import com.campus.marketplace.dto.ProductDto;
import com.campus.marketplace.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) { this.productService = productService; }

    @GetMapping
    public Result<Map<String, Object>> page(@RequestParam(required = false) Integer page,
                                            @RequestParam(required = false) Integer size,
                                            @RequestParam(required = false) Long categoryId,
                                            @RequestParam(required = false) String conditionLevel,
                                            @RequestParam(required = false) BigDecimal minPrice,
                                            @RequestParam(required = false) BigDecimal maxPrice,
                                            @RequestParam(required = false) String sort) {
        return Result.ok(productService.page(
                new ProductDto.PageReq(page, size, categoryId, conditionLevel, minPrice, maxPrice, sort)));
    }

    @GetMapping("/search")
    public Result<Object> search(@RequestParam String keyword) {
        return Result.ok(productService.search(keyword));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(productService.detail(id));
    }

    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody ProductDto.SaveReq req) {
        return Result.ok(productService.create(AuthContext.userId(), req));
    }

    @PutMapping("/{id}")
    public Result<Map<String, Object>> update(@PathVariable Long id, @Valid @RequestBody ProductDto.SaveReq req) {
        return Result.ok(productService.update(AuthContext.userId(), id, req));
    }

    @PutMapping("/{id}/off-shelf")
    public Result<Void> offShelf(@PathVariable Long id) {
        productService.changeStatus(AuthContext.userId(), id, "off_shelf");
        return Result.ok();
    }

    @PutMapping("/{id}/on-sale")
    public Result<Void> onSale(@PathVariable Long id) {
        productService.changeStatus(AuthContext.userId(), id, "on_sale");
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productService.softDelete(AuthContext.userId(), id);
        return Result.ok();
    }

    @PostMapping("/{id}/favorite")
    public Result<Map<String, Object>> favorite(@PathVariable Long id) {
        return Result.ok(productService.toggleFavorite(AuthContext.userId(), id));
    }
}
