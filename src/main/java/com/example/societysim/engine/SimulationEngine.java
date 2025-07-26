package com.example.societysim.engine;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class SimulationEngine {
    private final List<ITickable> systems = new ArrayList<>();
    private final List<ITickable> pendingAdditions = new ArrayList<>();
    private final List<ITickable> pendingRemovals = new ArrayList<>();
    private boolean isUpdating = false;
    
    // Speed control
    private boolean isPaused = false;
    private int speedMultiplier = 1; // 1 = normal speed, 2 = 2x, 3 = 4x, 4 = 8x
    private static final int[] SPEED_FACTORS = {1, 2, 4, 8}; // Mapping from speedMultiplier to actual speed factor
    private static final String[] SPEED_LABELS = {"1x", "2x", "4x", "8x"}; // Labels for speed display

    public SimulationEngine(Duration tickDuration) {
        // tickDuration reserved for future use
    }

    /**
     * Registers a system to be ticked each update.
     * If this method is called during a tick, the system will be added
     * after the current tick completes.
     *
     * @param system the system to register
     */
    public void registerSystem(ITickable system) {
        if (isUpdating) {
            // If we're currently updating, queue the addition for later
            pendingAdditions.add(system);
        } else {
            // Otherwise add it immediately
            systems.add(system);
        }
    }

    /**
     * Unregisters a system from being ticked.
     * If this method is called during a tick, the system will be removed
     * after the current tick completes.
     *
     * @param system the system to unregister
     * @return true if the system was found and will be removed
     */
    public boolean unregisterSystem(ITickable system) {
        if (isUpdating) {
            // If we're currently updating, queue the removal for later
            pendingRemovals.add(system);
            return systems.contains(system);
        } else {
            // Otherwise remove it immediately
            return systems.remove(system);
        }
    }

    /**
     * Updates all registered systems once.
     * Respects pause state and speed multiplier.
     */
    public void tick() {
        if (isPaused) {
            return; // Skip ticking when paused
        }
        
        isUpdating = true;

        try {
            // Create a copy of the systems list to safely iterate
            List<ITickable> systemsCopy = new ArrayList<>(systems);

            for (ITickable sys : systemsCopy) {
                sys.tick();
            }
        } finally {
            isUpdating = false;

            // Process any pending additions and removals
            systems.removeAll(pendingRemovals);
            systems.addAll(pendingAdditions);

            pendingRemovals.clear();
            pendingAdditions.clear();
        }
    }
    
    /**
     * Gets the current speed factor for timing calculations.
     * @return the actual speed multiplier (1, 2, 4, or 8)
     */
    public int getSpeedFactor() {
        return SPEED_FACTORS[speedMultiplier - 1];
    }
    
    /**
     * Gets the current speed label.
     * @return the speed label (e.g., "2x")
     */
    public String getSpeedLabel() {
        return SPEED_LABELS[speedMultiplier - 1];
    }
    
    /**
     * Toggles between paused and running state.
     * @return true if now paused, false if now running
     */
    public boolean togglePause() {
        isPaused = !isPaused;
        return isPaused;
    }
    
    /**
     * Sets the pause state directly.
     * @param paused true to pause, false to resume
     */
    public void setPaused(boolean paused) {
        this.isPaused = paused;
    }
    
    /**
     * Gets the current pause state.
     * @return true if paused, false if running
     */
    public boolean isPaused() {
        return isPaused;
    }
    
    /**
     * Cycles through speed multipliers (1x -> 2x -> 4x -> 8x -> 1x).
     * @return the new speed label
     */
    public String cycleSpeed() {
        speedMultiplier = (speedMultiplier % 4) + 1;
        return getSpeedLabel();
    }
    
    /**
     * Sets the speed multiplier directly.
     * @param multiplier the speed multiplier index (1-4)
     * @return the new speed label, or null if invalid multiplier
     */
    public String setSpeedMultiplier(int multiplier) {
        if (multiplier >= 1 && multiplier <= 4) {
            speedMultiplier = multiplier;
            return getSpeedLabel();
        }
        return null;
    }
    
    /**
     * Gets the current speed multiplier index.
     * @return the speed multiplier index (1-4)
     */
    public int getSpeedMultiplier() {
        return speedMultiplier;
    }
}