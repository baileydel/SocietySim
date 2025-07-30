package com.example.societysim.engine;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe container for sharing performance statistics between 
 * simulation and rendering threads.
 */
public class ThreadSafeStats {
    private final AtomicReference<Double> tps = new AtomicReference<>(0.0);
    private final AtomicReference<Double> fps = new AtomicReference<>(0.0);
    
    /**
     * Updates the TPS value (called from simulation thread).
     */
    public void updateTps(double newTps) {
        tps.set(newTps);
    }
    
    /**
     * Updates the FPS value (called from render thread).
     */
    public void updateFps(double newFps) {
        fps.set(newFps);
    }
    
    /**
     * Gets the current TPS value (thread-safe).
     */
    public double getTps() {
        return tps.get();
    }
    
    /**
     * Gets the current FPS value (thread-safe).
     */
    public double getFps() {
        return fps.get();
    }
}