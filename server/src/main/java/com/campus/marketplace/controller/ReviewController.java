package com.campus.marketplace.controller;

import com.campus.marketplace.common.Result;
import com.campus.marketplace.config.AuthContext;
import com.campus.marketplace.dto.ReviewDto;
import com.campus.marketplace.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) { this.reviewService = reviewService; }

    @PostMapping("/reviews")
    public Result<Object> create(@Valid @RequestBody ReviewDto.CreateReq req) {
        return Result.ok(reviewService.create(AuthContext.userId(), req));
    }

    @GetMapping("/users/{id}/reviews")
    public Result<Object> received(@PathVariable Long id) {
        return Result.ok(reviewService.received(id));
    }
}
