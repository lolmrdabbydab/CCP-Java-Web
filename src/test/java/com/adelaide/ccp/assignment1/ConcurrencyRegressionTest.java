package com.adelaide.ccp.assignment1;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

// -= Tests =-
// HTTP client threads against running embedded server
// Dirties shared StatsService counters -> fresh context after
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ConcurrencyRegressionTest {

    // -= Variables =-
    @LocalServerPort
    private int port;

    private String baseUrl() {
        return "http://localhost:" + port;
    }

    // -= Functions =-
    // >200 real concurrent blocking requests -> no crashes, no errors, reasonable latency
    @Test
    void handlesTwoHundredPlusConcurrentBlockingRequests() throws InterruptedException {
        int requestCount = 250;
        HttpClient client = HttpClient.newHttpClient();
        ExecutorService executor = Executors.newFixedThreadPool(requestCount);
        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < requestCount; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(baseUrl() + "/api/v1/global/stats"))
                            .GET().build();
                    HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
                    if (response.statusCode() == 200) {
                        successCount.incrementAndGet();
                    } else {
                        failureCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                }
            }));
        }

        ready.await();
        long start = System.nanoTime();
        go.countDown();
        for (Future<?> f : futures) {
            try {
                f.get(30, TimeUnit.SECONDS);
            } catch (Exception ignored) {
                // counted (failureCount inside task)
            }
        }
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        executor.shutdown();

        assertThat(failureCount.get()).isEqualTo(0);
        assertThat(successCount.get()).isEqualTo(requestCount);
        assertThat(elapsedMs).isLessThan(10_000);
    }

    // Race-condition regression: concurrent stat increments must land (no lost updates)
    @Test
    void concurrentTranscribeCallsProduceExactStatsCounts() throws Exception {
        int callCount = 100;
        HttpClient client = HttpClient.newHttpClient();
        ExecutorService executor = Executors.newFixedThreadPool(callCount);
        CountDownLatch ready = new CountDownLatch(callCount);
        CountDownLatch go = new CountDownLatch(1);

        String boundary = "----concurrencyTestBoundary";
        String multipartBody = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"audio\"; filename=\"a.wav\"\r\n"
                + "Content-Type: audio/wav\r\n\r\n"
                + "fake-audio-bytes"
                + "\r\n--" + boundary + "--\r\n";

        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < callCount; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                go.await();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl() + "/api/v1/speech/transcribe"))
                        .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                        .POST(HttpRequest.BodyPublishers.ofString(multipartBody))
                        .build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                return response.statusCode();
            }));
        }

        ready.await();
        go.countDown();
        for (Future<Integer> f : futures) {
            assertThat(f.get(30, TimeUnit.SECONDS)).isEqualTo(200);
        }
        executor.shutdown();

        HttpRequest statsRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + "/api/v1/global/stats"))
                .GET().build();
        HttpResponse<String> statsResponse = client.send(statsRequest, HttpResponse.BodyHandlers.ofString());

        // MockSttService returns fixed 10 input / 5 output tokens per call -> expected sum
        assertThat(statsResponse.body()).contains("\"inputTokens\":" + (10L * callCount));
        assertThat(statsResponse.body()).contains("\"outputTokens\":" + (5L * callCount));
    }
}
