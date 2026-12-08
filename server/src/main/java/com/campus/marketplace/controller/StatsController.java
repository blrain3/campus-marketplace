package com.campus.marketplace.controller;

import com.campus.marketplace.common.Result;
import com.campus.marketplace.service.CategoryService;
import com.campus.marketplace.service.StatsService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class StatsController {

    private final StatsService statsService;
    private final CategoryService categoryService;

    public StatsController(StatsService statsService, CategoryService categoryService) {
        this.statsService = statsService;
        this.categoryService = categoryService;
    }

    @GetMapping("/stats/category")
    public Result<Object> category() { return Result.ok(statsService.category()); }

    @GetMapping("/stats/low-credit-sellers")
    public Result<Object> lowCredit(@RequestParam(defaultValue = "80") int threshold) {
        return Result.ok(statsService.lowCreditSellers(threshold));
    }

    @GetMapping("/stats/sellers")
    public Result<Object> sellers() { return Result.ok(statsService.sellerRanking()); }

    @GetMapping("/stats/monthly")
    public Result<Object> monthly() { return Result.ok(statsService.monthly()); }

    @GetMapping("/categories")
    public Result<Object> categories() { return Result.ok(categoryService.list()); }
}
