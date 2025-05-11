package com.example.societysim.engine;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class SimulationEngine {
    private final List<ITickable> systems = new ArrayList<>();
    private final List<ITickable> pendingAdditions = new ArrayList<>();
    private final List<ITickable> pendingRemovals = new ArrayList<>();
    private boolean isUpdating = false;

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
     */
    public void tick() {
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
}