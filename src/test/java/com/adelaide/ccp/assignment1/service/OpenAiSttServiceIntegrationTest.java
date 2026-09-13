package com.adelaide.ccp.assignment1.service;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

// -= Tests =-
class OpenAiSttServiceIntegrationTest {

    @Test
    void transcribesRealAudioViaLiveApi() throws IOException {
        String apiKey = System.getenv("OPENAI_API_KEY");
        Assumptions.assumeTrue(apiKey != null && !apiKey.isBlank(), "OPENAI_API_KEY not set");

        byte[] audio = Files.readAllBytes(Path.of("src/test/resources/sample-audio.wav"));
        OpenAiSttService service = new OpenAiSttService(apiKey);

        try {
            TranscriptionResult result = service.transcribe(audio, "sample-audio.wav");
            assertThat(result.text()).isNotBlank();
        } catch (RestClientResponseException e) {
            boolean quotaExhausted = e.getResponseBodyAsString().contains("insufficient_quota");
            Assumptions.assumeTrue(!quotaExhausted, "OpenAI account has no credits: " + e.getResponseBodyAsString());
            throw e;
        }
    }
}
