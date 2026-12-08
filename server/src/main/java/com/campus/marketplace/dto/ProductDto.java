package com.campus.marketplace.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public class ProductDto {

    public record SaveReq(
            @NotBlank String title,
            String description,
            @NotNull @DecimalMin("0.01") BigDecimal price,
            BigDecimal originalPrice,
            @NotBlank String conditionLevel,
            @NotNull Long categoryId,
            List<String> images) {}

    public record PageReq(Integer page, Integer size, Long categoryId, String conditionLevel,
                          BigDecimal minPrice, BigDecimal maxPrice, String sort) {}
}
