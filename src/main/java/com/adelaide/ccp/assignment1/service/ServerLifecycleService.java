package com.adelaide.ccp.assignment1.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;

// -= Service =-
@Service
public class ServerLifecycleService {

    // -= Variables =-
    private final Instant startInstant = Instant.now();
    // CAS-guarded, not read-then-write (expect one concurrent caller to succeed, others to fail)
    private final AtomicBoolean shutdownInProgress = new AtomicBoolean(false);

    // -= Functions =-
    public Instant startInstant() {
        return startInstant;
    }

    public double uptimeSeconds() {
        return Duration.between(startInstant, Instant.now()).toNanos() / 1_000_000_000.0;
    }

    // true only for the single caller that flips false -> true first
    public boolean tryBeginShutdown() {
        return shutdownInProgress.compareAndSet(false, true);
    }
}
