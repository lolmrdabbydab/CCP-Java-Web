package com.adelaide.ccp.assignment1.controller;

import com.adelaide.ccp.assignment1.service.NoOpShutdownExecutor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// -= Tests =-
@SpringBootTest
@AutoConfigureMockMvc
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NoOpShutdownExecutor shutdownExecutor;

    @Test
    void uptimeReturnsExpectedShape() throws Exception {
        mockMvc.perform(get("/api/v1/admin/uptime"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.utcServerStart", notNullValue()))
                .andExpect(jsonPath("$.utcNow", notNullValue()))
                .andExpect(jsonPath("$.serverUptimeSeconds", notNullValue()));
    }

    // First shutdown call accepted -> immediate second call rejected as already-in-progress
    @Test
    void secondShutdownCallWhileInProgressIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/admin/shutdown"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message", notNullValue()));

        mockMvc.perform(post("/api/v1/admin/shutdown"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/v1/admin/shutdown"));

        // termination trigger
        assertThat(shutdownExecutor.triggerCount()).isEqualTo(1);
    }
}
