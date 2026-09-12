package com.adelaide.ccp.assignment1.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// -= Tests =-
// MockMvc controller layer ( MockSttService active under "test" profile)
// Dirties shared StatsService singleton -> force fresh context after, so that
// StatsControllerTest's "starts at zero" remain true regardless of run order
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class TranscribeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // Audio in -> text out & stats counters increment (mock's fixed usage)
    @Test
    void transcribeReturnsTextAndIncrementsStats() throws Exception {
        MockMultipartFile audio = new MockMultipartFile("audio", "clip.wav", "audio/wav", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/v1/speech/transcribe").file(audio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text", not("")));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/global/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inputTokens").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$.outputTokens").value(org.hamcrest.Matchers.greaterThan(0)));
    }
}
