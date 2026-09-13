package com.adelaide.ccp.assignment1.service;

// -= Service =-
// Transcribes audio bytes to text
public interface SttService {
    TranscriptionResult transcribe(byte[] audio, String filename);
}