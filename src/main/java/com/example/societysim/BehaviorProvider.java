package com.example.societysim;

import com.example.societysim.ai.Behavior;

import java.util.List;

/**
 * @author Bailey Delker
 * @created 05/05/2025 - 10:04 AM
 * @project SocietySim
 */
public interface BehaviorProvider {



    /**
     * Provides a list of all available behaviors.
     *
     * @return a list of all behaviors
     */
    List<Behavior> getAllBehaviors();
}
