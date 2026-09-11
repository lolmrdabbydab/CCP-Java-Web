package com.adelaide.ccp.assignment1.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

// -= Service =-
// Test-only fake: records triggers w/o ever touching the JVM/context
@Component
@Profile("test")
public class NoOpShutdownExecutor implements ShutdownExecutor {

    // -= Variables =-
    private final AtomicInteger triggerCount = new AtomicInteger(0);

    // -= Functions =-
    @Override
    public void triggerShutdown() {
        triggerCount.incrementAndGet();
    }

    public int triggerCount() {
        return triggerCount.get();
    }
}
