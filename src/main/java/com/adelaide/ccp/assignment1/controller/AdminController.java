package com.adelaide.ccp.assignment1.controller;

import com.adelaide.ccp.assignment1.dto.ErrorResponse;
import com.adelaide.ccp.assignment1.dto.ShutdownResponse;
import com.adelaide.ccp.assignment1.dto.UptimeResponse;
import com.adelaide.ccp.assignment1.service.ServerLifecycleService;
import com.adelaide.ccp.assignment1.service.ShutdownExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

// -= Controller =-
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    // -= Variables =-
    private static final Logger log = LoggerFactory.getLogger(AdminController.class);
    private final ServerLifecycleService lifecycle;
    private final ShutdownExecutor shutdownExecutor;

    // -= Constructor =-
    public AdminController(ServerLifecycleService lifecycle, ShutdownExecutor shutdownExecutor) {
        this.lifecycle = lifecycle;
        this.shutdownExecutor = shutdownExecutor;
    }

    // -= Functions =-
    @GetMapping("/uptime")
    public UptimeResponse getUptime() {
        return new UptimeResponse(lifecycle.startInstant(), Instant.now(), lifecycle.uptimeSeconds());
    }

    // 202 for single success caller | 409 for every other concurrent/later caller
    @PostMapping("/shutdown")
    public ResponseEntity<?> shutdown() {
        if (lifecycle.tryBeginShutdown()) {
            log.info("Graceful shutdown accepted; termination sequence starting");
            shutdownExecutor.triggerShutdown();
            return ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body(new ShutdownResponse("Graceful shutdown requested."));
        }
        log.warn("Shutdown request rejected: shutdown already in progress");
        ErrorResponse error = new ErrorResponse(Instant.now(), 409, "Conflict",
                "Graceful shutdown is already in progress.", "/api/v1/admin/shutdown");
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
}
