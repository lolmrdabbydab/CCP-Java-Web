package com.adelaide.ccp.assignment1.controller;

import com.adelaide.ccp.assignment1.dto.ErrorResponse;
import com.adelaide.ccp.assignment1.service.SttService;
import com.adelaide.ccp.assignment1.service.StatsService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.HttpClientErrorException;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

// -= Tests =-
// unit test (isolates controller's own error-translation logic w/o touching  OpenAI network)
class TranscribeControllerErrorHandlingTest {

    // Upstream STT failure -> 502 + client-safe ErrorResponse quoting OpenAI's own message
    @Test
    void upstreamFailureIsTranslatedToClientSafeError() {
        String openAiErrorBody = "{\"error\":{\"message\":\"You have no credits remaining.\","
                + "\"type\":\"insufficient_quota\"}}";
        SttService failingStt = (audio, filename) -> {
            throw HttpClientErrorException.create(HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests",
                    HttpHeaders.EMPTY, openAiErrorBody.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
        };
        StatsService stats = new StatsService();
        TranscribeController controller = new TranscribeController(failingStt, stats);
        MockMultipartFile audio = new MockMultipartFile("audio", new byte[]{1});

        ResponseEntity<?> response = controller.transcribe(audio);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
        ErrorResponse body = (ErrorResponse) response.getBody();
        assertThat(body.message()).contains("insufficient_quota");
        assertThat(body.path()).isEqualTo("/api/v1/speech/transcribe");
        assertThat(stats.inputTokens()).isEqualTo(0);
    }
}
