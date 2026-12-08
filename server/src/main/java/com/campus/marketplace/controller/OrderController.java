package com.campus.marketplace.controller;

import com.campus.marketplace.common.Result;
import com.campus.marketplace.config.AuthContext;
import com.campus.marketplace.dto.OrderDto;
import com.campus.marketplace.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) { this.orderService = orderService; }

    @PostMapping
    public Result<Object> create(@Valid @RequestBody OrderDto.CreateReq req) {
        return Result.ok(orderService.create(AuthContext.userId(), req));
    }

    @GetMapping("/buying")
    public Result<Object> buying() { return Result.ok(orderService.buying(AuthContext.userId())); }

    @GetMapping("/selling")
    public Result<Object> selling() { return Result.ok(orderService.selling(AuthContext.userId())); }

    @PutMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        orderService.confirm(AuthContext.userId(), id);
        return Result.ok();
    }

    @PutMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id) {
        orderService.reject(AuthContext.userId(), id);
        return Result.ok();
    }

    @PutMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id, @RequestBody(required = false) OrderDto.CompleteReq req) {
        orderService.complete(AuthContext.userId(), id, req == null ? null : req.remark());
        return Result.ok();
    }

    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancel(AuthContext.userId(), id);
        return Result.ok();
    }
}
