package com.campus.marketplace.controller;

import com.campus.marketplace.common.Result;
import com.campus.marketplace.config.AuthContext;
import com.campus.marketplace.dto.AuthDto;
import com.campus.marketplace.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/register")
    public Result<Map<String, Object>> register(@Valid @RequestBody AuthDto.RegisterReq req) {
        return Result.ok(authService.register(req, null));
    }

    @PostMapping("/auth/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody AuthDto.LoginReq req) {
        return Result.ok(authService.login(req));
    }

    @GetMapping("/users/me")
    public Result<Map<String, Object>> me() {
        return Result.ok(authService.me(AuthContext.userId()));
    }

    @GetMapping("/users/me/credit-logs")
    public Result<Object> creditLogs(@RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        return Result.ok(authService.creditLogs(AuthContext.userId(), page, size));
    }
}
