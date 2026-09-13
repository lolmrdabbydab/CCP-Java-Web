package com.adelaide.ccp.assignment1.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// -= Service =-
// Active under "test" profile -> no network, no key needed for fast/free iteration
@Component
@Profile("test")
public class MockSttService implements SttService {

    // -= Functions =-
    @Override
    public TranscriptionResult transcribe(byte[] audio, String filename) {
        return new TranscriptionResult("mock transcription result", 10, 5);
    }
}
