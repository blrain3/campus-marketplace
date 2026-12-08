package com.campus.marketplace.controller;

import com.campus.marketplace.common.Result;
import com.campus.marketplace.config.AuthContext;
import com.campus.marketplace.dto.ReportDto;
import com.campus.marketplace.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ReportService reportService;

    public AdminController(ReportService reportService) { this.reportService = reportService; }

    @GetMapping("/reports/over-threshold")
    public Result<Object> overThreshold(@RequestParam(defaultValue = "3") int threshold) {
        return Result.ok(reportService.overThreshold(threshold));
    }

    @PutMapping("/reports/{id}/handle")
    public Result<Void> handle(@PathVariable Long id, @Valid @RequestBody ReportDto.HandleReq req) {
        reportService.handle(AuthContext.userId(), id, req);
        return Result.ok();
    }

    @PutMapping("/users/{id}/freeze")
    public Result<Void> freeze(@PathVariable Long id) {
        reportService.freeze(AuthContext.userId(), id, true);
        return Result.ok();
    }

    @PutMapping("/users/{id}/unfreeze")
    public Result<Void> unfreeze(@PathVariable Long id) {
        reportService.freeze(AuthContext.userId(), id, false);
        return Result.ok();
    }
}
