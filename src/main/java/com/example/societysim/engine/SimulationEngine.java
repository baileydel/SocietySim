package com.example.societysim.engine;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class SimulationEngine {
    private final List<ITickable> systems = new ArrayList<>();

    public SimulationEngine(Duration tickDuration) {
        // tickDuration reserved for future use
    }

    public void registerSystem(ITickable system) {
        systems.add(system);
    }

    public void tick() {
        for (ITickable sys : systems) {
            sys.tick();
        }
    }
}

// Stub systems