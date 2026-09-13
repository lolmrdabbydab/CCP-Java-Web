package com.adelaide.ccp.assignment1.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

// -= Service =-
// STT adapter -> response shape confirmed usage.{input_tokens,output_tokens}, extra fields (type, total_tokens, ...) ignored.
@Component
@Profile("!test")
public class OpenAiSttService implements SttService {

    // -= Variables =-
    private static final Logger log = LoggerFactory.getLogger(OpenAiSttService.class);
    private static final String ENDPOINT = "https://api.openai.com/v1/audio/transcriptions";
    private static final String MODEL = "gpt-4o-mini-transcribe";

    private final RestClient restClient;
    private final String apiKey;

    // Read off environment only, not stored in file
    public OpenAiSttService() {
        this(System.getenv("OPENAI_API_KEY"));
    }

    // Package-visible: lets the integration test inject a key explicitly
    OpenAiSttService(String apiKey) {
        this.apiKey = apiKey;
        this.restClient = RestClient.create();
    }

    // -= Functions =-
    @Override
    public TranscriptionResult transcribe(byte[] audio, String filename) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        // filename/extension -> OpenAI infers format from it
        body.add("file", new ByteArrayResource(audio) {
            @Override
            public String getFilename() {
                return filename;
            }
        });
        body.add("model", MODEL);
        body.add("response_format", "json");

        // Logs endpoint/model only, keeps the Authorization header and audio bytes out of it
        log.info("Calling OpenAI STT service: endpoint={}, model={}", ENDPOINT, MODEL);
        OpenAiTranscriptionResponse response = restClient.post()
                .uri(ENDPOINT)
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(OpenAiTranscriptionResponse.class);

        // usage is only present on newer gpt-4o-*-transcribe models -> default 0 if absent
        long inputTokens = response.usage() != null ? response.usage().inputTokens() : 0;
        long outputTokens = response.usage() != null ? response.usage().outputTokens() : 0;
        log.info("OpenAI STT call succeeded: inputTokens={}, outputTokens={}", inputTokens, outputTokens);
        return new TranscriptionResult(response.text(), inputTokens, outputTokens);
    }

    // -= Model =-
    private record OpenAiTranscriptionResponse(String text, Usage usage) {
    }

    private record Usage(
            @JsonProperty("input_tokens") long inputTokens,
            @JsonProperty("output_tokens") long outputTokens) {
    }
}
