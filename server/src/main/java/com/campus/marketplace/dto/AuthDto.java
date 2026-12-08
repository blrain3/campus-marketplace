package com.campus.marketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDto {

    public record RegisterReq(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank @Size(min = 6, max = 64) String password,
            @NotBlank String nickname,
            String studentNo,
            String phone,
            String email) {}

    public record LoginReq(@NotBlank String username, @NotBlank String password) {}

    public record LoginResp(String token, Long userId, String nickname, String role, Integer creditScore) {}
}
