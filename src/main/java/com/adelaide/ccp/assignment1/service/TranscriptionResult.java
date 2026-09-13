package com.adelaide.ccp.assignment1.service;

// -= Model =-
// Carries token counts alongside the text so stats can be recorded without a second call
public record TranscriptionResult(String text, long inputTokens, long outputTokens) {
}
