package com.example.societysim.engine;

import com.example.societysim.Tickable;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class SimulationEngine {
    private final List<Tickable> systems = new ArrayList<>();

    public SimulationEngine(Duration tickDuration) {
        // tickDuration reserved for future use
    }

    public void registerSystem(Tickable system) {
        systems.add(system);
    }

    public void tick() {
        for (Tickable sys : systems) {
            sys.tick();
        }
    }
}

// Stub systems