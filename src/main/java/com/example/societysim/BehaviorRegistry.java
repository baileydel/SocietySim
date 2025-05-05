package com.example.societysim;

import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.tasks.Brain;
import com.example.societysim.tasks.WanderBehavior;
import com.example.societysim.tasks.SleepingBehavior;
import com.example.societysim.tasks.AggressiveFarmingBehavior;
import com.example.societysim.tasks.CookingBehavior;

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
        // Every entity should be able to wander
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
        // Register default behaviors first
        registerDefaultBehaviors(brain);

        // Register role-specific behaviors for villagers
        if (entity instanceof Villager) {
            Villager villager = (Villager) entity;
            registerVillagerBehaviors(villager, brain);
        }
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

        // Common behaviors for all villagers
        brain.addBehavior(new SleepingBehavior(calendar));

        // Role-specific behaviors
        String role = villager.getRole();

        if ("Farmer".equals(role)) {
            // Add aggressive farming behavior that ensures farmers always have tasks
            brain.addBehavior(new AggressiveFarmingBehavior());
        } else if ("Baker".equals(role)) {
            brain.addBehavior(new CookingBehavior());
        }
    }
}