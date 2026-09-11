package com.adelaide.ccp.assignment1.service;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

// -= Tests =-
class ServerLifecycleServiceTest {

    // Two threads race to accept shutdown (expect one accepted, one rejected)
    @Test
    void onlyOneConcurrentShutdownRequestIsAccepted() throws InterruptedException {
        ServerLifecycleService lifecycle = new ServerLifecycleService();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger acceptedCount = new AtomicInteger(0);

        Runnable attempt = () -> {
            ready.countDown();
            try {
                go.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (lifecycle.tryBeginShutdown()) {
                acceptedCount.incrementAndGet();
            }
        };

        Thread t1 = new Thread(attempt);
        Thread t2 = new Thread(attempt);
        t1.start();
        t2.start();
        ready.await();
        go.countDown();
        t1.join();
        t2.join();

        assertThat(acceptedCount.get()).isEqualTo(1);
    }
}
