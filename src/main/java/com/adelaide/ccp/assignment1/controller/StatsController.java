package com.adelaide.ccp.assignment1.controller;

import com.adelaide.ccp.assignment1.dto.GlobalStatsResponse;
import com.adelaide.ccp.assignment1.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// -= Controller =-
@RestController
public class StatsController {

    // -= Variables =-
    private final StatsService stats;

    public StatsController(StatsService stats) {
        this.stats = stats;
    }

    // -= Functions =-
    @GetMapping("/api/v1/global/stats")
    public GlobalStatsResponse getGlobalStats() {
        return new GlobalStatsResponse(stats.inputTokens(), stats.outputTokens());
    }
}
