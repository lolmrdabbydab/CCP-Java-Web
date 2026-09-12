package com.adelaide.ccp.assignment1.controller;

import com.adelaide.ccp.assignment1.dto.TranscriptionResponse;
import com.adelaide.ccp.assignment1.service.SttService;
import com.adelaide.ccp.assignment1.service.StatsService;
import com.adelaide.ccp.assignment1.service.TranscriptionResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;

// -= Controller =-
@RestController
public class TranscribeController {

    // -= Variables =-
    private final SttService sttService;
    private final StatsService stats;

    public TranscribeController(SttService sttService, StatsService stats) {
        this.sttService = sttService;
        this.stats = stats;
    }

    // -= Functions =-
    // Audio in -> STT text out, & record token usage for the global stats endpoint
    @PostMapping("/api/v1/speech/transcribe")
    public TranscriptionResponse transcribe(@RequestParam("audio") MultipartFile audio) {
        byte[] bytes;
        try {
            bytes = audio.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        TranscriptionResult result = sttService.transcribe(bytes);
        stats.recordUsage(result.inputTokens(), result.outputTokens());
        return new TranscriptionResponse(result.text());
    }
}
