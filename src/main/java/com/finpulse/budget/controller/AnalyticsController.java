package com.finpulse.budget.controller;

import com.finpulse.budget.dto.DashboardResponse;
import com.finpulse.budget.service.AnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the fully-computed analytics dashboard payload.
 */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(@RequestParam(name = "month", required = false) String month) {
        return analyticsService.getDashboard(month);
    }
}
