package com.example.societysim.ai;

import com.example.societysim.ai.behaviors.ObtainFoodBehavior;
import com.example.societysim.ai.behaviors.SleepingBehavior;
import com.example.societysim.ai.behaviors.WanderBehavior;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.engine.CalendarSystem;

/**
 * Factory class that registers standard behaviors to different entity types.
 * This class centralizes behavior registration and makes it easy to apply role-specific
 * behaviors to entities.
 */
public class BehaviorRegistry {
    // Reference to the calendar system for time-dependent behaviors
    private static CalendarSystem calendar;

    /**
     * Sets the calendar system for time-dependent behaviors.
     * Must be called before registering behaviors.
     *
     * @param calendarSystem the calendar system
     */
    public static void setCalendarSystem(CalendarSystem calendarSystem) {
        calendar = calendarSystem;
    }

    /**
     * Registers default behaviors for any entity.
     * These are the most basic behaviors that all entities should have.
     *
     * @param brain the brain to register behaviors to
     */
    public static void registerDefaultBehaviors(Brain brain) {
        // Every entity should be able to wander - add this last so it has lowest priority
        // and is easily interruptible
        brain.addBehavior(new WanderBehavior());
    }

    /**
     * Registers appropriate behaviors based on the entity's type and role.
     * This is the main method to call when setting up an entity's AI.
     *
     * @param entity the entity to register behaviors for
     * @param brain the brain to register behaviors to
     */
    public static void registerBehaviors(Entity entity, Brain brain) {
        // Register role-specific behaviors for villagers first
        if (entity instanceof Villager) {
            Villager villager = (Villager) entity;
            registerVillagerBehaviors(villager, brain);
        }

        // Register default behaviors last (so they have lowest priority)
        registerDefaultBehaviors(brain);
    }

    /**
     * Registers behaviors specific to villagers based on their role.
     *
     * @param villager the villager to register behaviors for
     * @param brain the brain to register behaviors to
     */
    private static void registerVillagerBehaviors(Villager villager, Brain brain) {
        // Ensure we have a calendar for time-dependent behaviors
        if (calendar == null) {
            System.err.println("Warning: Calendar not set in BehaviorRegistry. Time-dependent behaviors will not work correctly.");
            return;
        }

        // Wander behavior is default

        // Common behaviors for all villagers

        brain.addBehavior(new ObtainFoodBehavior());
        brain.addBehavior(new SleepingBehavior(calendar));

        // Add job-specific behaviors if the villager has a job
        if (villager.getCurrentJob() != null) {
            for (Behavior b: villager.getCurrentJob().getAllBehaviors()) {
                brain.addBehavior(b);
            }
        }
    }
}