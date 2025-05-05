package com.example.societysim;

import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.tasks.Brain;
import com.example.societysim.tasks.WanderBehavior;

/**
 * Factory class that registers standard behaviors to different entity types.
 * This centralizes behavior registration and makes it easy to apply role-specific
 * behaviors to entities.
 */
public class BehaviorRegistry {
    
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
        // For now, we only have the default behaviors
        // This method is a placeholder for future role-specific behaviors
    }
}