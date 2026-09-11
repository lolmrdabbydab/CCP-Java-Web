package com.adelaide.ccp.assignment1.service;

import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicLong;

// -= Service =-
// Atomic from java.util.concurrent.atomic -> used to ensure thread safety when updating counters (concurrent environment)
@Service
public class StatsService {

    // -= Variables =-
    private final AtomicLong inputTokens = new AtomicLong(0);
    private final AtomicLong outputTokens = new AtomicLong(0);

    // -= Functions =-
    public long inputTokens() {
        return inputTokens.get();
    }

    public long outputTokens() {
        return outputTokens.get();
    }

    public void recordUsage(long inputTokensUsed, long outputTokensUsed) {
        inputTokens.addAndGet(inputTokensUsed);
        outputTokens.addAndGet(outputTokensUsed);
    }
}
