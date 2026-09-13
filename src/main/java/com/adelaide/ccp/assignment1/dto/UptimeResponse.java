package com.adelaide.ccp.assignment1.dto;

import java.time.Instant;

// Both timestamps included so the client isn't trusting the server's arithmetic
public record UptimeResponse(Instant utcServerStart, Instant utcNow, double serverUptimeSeconds) {
}
