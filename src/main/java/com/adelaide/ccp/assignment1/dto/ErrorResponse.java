package com.adelaide.ccp.assignment1.dto;

import java.time.Instant;

// Standard error body reused across every endpoint
public record ErrorResponse(Instant timestamp, int status, String error, String message, String path) {
}
