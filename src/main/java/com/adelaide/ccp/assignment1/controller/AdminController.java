package com.adelaide.ccp.assignment1.controller;

import com.adelaide.ccp.assignment1.dto.UptimeResponse;
import com.adelaide.ccp.assignment1.service.ServerLifecycleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

// -= Controller =-
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    // -= Variables =-
    private final ServerLifecycleService lifecycle;

    // -= Constructor =-
    public AdminController(ServerLifecycleService lifecycle) {
        this.lifecycle = lifecycle;
    }

    // -= Functions =-
    @GetMapping("/uptime")
    public UptimeResponse getUptime() {
        return new UptimeResponse(lifecycle.startInstant(), Instant.now(), lifecycle.uptimeSeconds());
    }
}
