package com.adelaide.ccp.assignment1.dto;

// Counters reset on restart since nothing here is persisted
public record GlobalStatsResponse(long inputTokens, long outputTokens) {
}
