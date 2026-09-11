package com.adelaide.ccp.assignment1.service;

// -= Service =-
// Seam for  process terminating (separate from accept/reject decision)
public interface ShutdownExecutor {
    void triggerShutdown();
}
