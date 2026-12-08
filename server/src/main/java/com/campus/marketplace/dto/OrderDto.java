package com.campus.marketplace.dto;

import jakarta.validation.constraints.NotNull;

public class OrderDto {
    public record CreateReq(@NotNull Long productId, String remark) {}
    public record CompleteReq(String remark) {}
}
