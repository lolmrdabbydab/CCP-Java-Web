package com.adelaide.ccp.assignment1.service;

import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// -= Service =-
// Delays past response-flush -> closes the context & exits JVM (graceful shutdown)
@Component
@Profile("!test")
public class RealShutdownExecutor implements ShutdownExecutor {

    // -= Variables =-
    private static final long RESPONSE_FLUSH_DELAY_MS = 500;
    private final ConfigurableApplicationContext context;

    public RealShutdownExecutor(ConfigurableApplicationContext context) {
        this.context = context;
    }

    // -= Functions =-
    @Override
    public void triggerShutdown() {
        Thread shutdownThread = new Thread(() -> {
            try {
                Thread.sleep(RESPONSE_FLUSH_DELAY_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            System.exit(SpringApplication.exit(context, () -> 0));
        });
        shutdownThread.setDaemon(true);
        shutdownThread.start();
    }
}
