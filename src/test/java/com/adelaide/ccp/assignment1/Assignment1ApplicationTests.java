package com.adelaide.ccp.assignment1;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

// -= Tests =-
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class Assignment1ApplicationTests {

    @Autowired
    private TestRestTemplate rest;

    // GET / must serve the single page w/ 200 & non-empty body
    @Test
    void rootPageServesSuccessfully() {
        ResponseEntity<String> resp = rest.getForEntity("/", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isNotBlank();
    }
}
