package com.campus.marketplace.controller;

import com.campus.marketplace.common.Result;
import com.campus.marketplace.config.AuthContext;
import com.campus.marketplace.dto.ReportDto;
import com.campus.marketplace.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) { this.reportService = reportService; }

    @PostMapping
    public Result<Object> create(@Valid @RequestBody ReportDto.CreateReq req) {
        return Result.ok(reportService.create(AuthContext.userId(), req));
    }

    @GetMapping("/mine")
    public Result<Object> mine() { return Result.ok(reportService.mine(AuthContext.userId())); }
}
