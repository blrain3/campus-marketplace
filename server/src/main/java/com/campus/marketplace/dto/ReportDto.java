package com.campus.marketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ReportDto {
    public record CreateReq(@NotBlank String targetType, Long targetProductId, Long targetUserId,
                            @NotBlank String reasonType, String reasonDetail) {}
    public record HandleReq(@NotNull Boolean valid, String result) {}
}
