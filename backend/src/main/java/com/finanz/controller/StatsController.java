package com.finanz.controller;

import com.finanz.dto.StatsDtos.DashboardResponse;
import com.finanz.dto.StatsDtos.SummaryResponse;
import com.finanz.security.SecurityUtils;
import com.finanz.service.StatsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/stats/summary")
    public SummaryResponse summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Integer meses) {
        return statsService.summary(SecurityUtils.currentUserId(), desde, hasta, meses);
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return statsService.dashboard(SecurityUtils.currentUserId());
    }
}
