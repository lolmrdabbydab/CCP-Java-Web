package com.adelaide.ccp.assignment1.controller;

import com.adelaide.ccp.assignment1.dto.ErrorResponse;
import com.adelaide.ccp.assignment1.dto.TranscriptionResponse;
import com.adelaide.ccp.assignment1.service.SttService;
import com.adelaide.ccp.assignment1.service.StatsService;
import com.adelaide.ccp.assignment1.service.TranscriptionResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;

// -= Controller =-
@RestController
public class TranscribeController {

    // -= Variables =-
    private static final Logger log = LoggerFactory.getLogger(TranscribeController.class);
    private final SttService sttService;
    private final StatsService stats;

    public TranscribeController(SttService sttService, StatsService stats) {
        this.sttService = sttService;
        this.stats = stats;
    }

    // -= Functions =-
    // Audio in -> STT text out, & record token usage for the global stats endpoint.
    // Translate Upstream STT failures to 502 (not 500, client-safe HTTP response)
    @PostMapping("/api/v1/speech/transcribe")
    public ResponseEntity<?> transcribe(@RequestParam("audio") MultipartFile audio) {
        byte[] bytes;
        try {
            bytes = audio.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        // filename (e.g. "recording.webm") lets STT adapter tell  upstream API actual audio format (guessing/hardcoding isn't accepted)
        String filename = audio.getOriginalFilename() != null ? audio.getOriginalFilename() : "audio";

        // Logs size/filename only, keeps the actual audio bytes out of the log line
        log.info("Transcription request received: filename={}, sizeBytes={}", filename, bytes.length);

        TranscriptionResult result;
        try {
            result = sttService.transcribe(bytes, filename);
        } catch (RestClientException e) {
            String message = "Upstream speech-to-text call failed: " + upstreamMessage(e);
            log.warn("Transcription failed upstream: {}", message);
            ErrorResponse error = new ErrorResponse(Instant.now(), HttpStatus.BAD_GATEWAY.value(), "Bad Gateway",
                    message, "/api/v1/speech/transcribe");
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error);
        }

        stats.recordUsage(result.inputTokens(), result.outputTokens());
        log.info("Transcription succeeded: inputTokens={}, outputTokens={}", result.inputTokens(), result.outputTokens());
        return ResponseEntity.ok(new TranscriptionResponse(result.text()));
    }

    // Prefers OpenAI's own error message/type over generic exception message
    private static String upstreamMessage(RestClientException e) {
        if (e instanceof RestClientResponseException responseException) {
            try {
                var node = new ObjectMapper().readTree(responseException.getResponseBodyAsString());
                var errorNode = node.path("error");
                String type = errorNode.path("type").asText(null);
                String message = errorNode.path("message").asText(null);
                if (type != null || message != null) {
                    return (type != null ? type : "error") + (message != null ? ": " + message : "");
                }
            } catch (Exception parseFailure) {
                // fall through to the raw exception message below
            }
        }
        return e.getMessage();
    }
}
