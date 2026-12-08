package com.campus.marketplace.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class ReviewDto {
    public record CreateReq(@NotNull Long orderId, @NotNull @Min(1) @Max(5) Integer rating, String content) {}
}
