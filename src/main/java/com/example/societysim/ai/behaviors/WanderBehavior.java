package com.example.societysim.ai.behaviors;

import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.ai.Behavior;
import com.example.societysim.tasks.Task;
import com.example.societysim.tasks.TaskWithPriority;
import com.example.societysim.tasks.WanderTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A basic behavior that causes entities to wander randomly.
 * This is a highly interruptible behavior that entities fall back to when they have
 * nothing better to do.
 */
public class WanderBehavior implements Behavior {
    private final Random random = new Random();
    // Keep priority very low so it's easily interrupted
    private static final int WANDER_PRIORITY = 1;

    @Override
    public boolean shouldExecute(Entity entity) {
        // Always available as a fallback
        return true;
    }

    @Override
    public List<TaskWithPriority> getTasks(Entity entity) {
        List<TaskWithPriority> tasks = new ArrayList<>();

        // If entity is a villager and in a village, wander near the village
        if (entity instanceof Villager) {
            Villager villager = (Villager) entity;

            float targetX, targetY;

            // Choose whether to stay near village or wander further
            if (random.nextFloat() < 0.7f) {
                // 70% chance to stay relatively close to home village
                float explorationRadius = villager.getHome().getSizeF() * 2;
                float centerX = villager.getHome().getX() + villager.getHome().getSizeF() / 2;
                float centerY = villager.getHome().getY() + villager.getHome().getSizeF() / 2;

                // Random angle and distance within radius
                float angle = random.nextFloat() * (float)Math.PI * 2;
                float distance = random.nextFloat() * explorationRadius;

                targetX = centerX + (float)Math.cos(angle) * distance;
                targetY = centerY + (float)Math.sin(angle) * distance;
            } else {
                // 30% chance to explore further away
                float randomDistance = 500 + random.nextFloat() * 500;
                float angle = random.nextFloat() * (float)Math.PI * 2;

                targetX = villager.getHome().getX() + (float)Math.cos(angle) * randomDistance;
                targetY = villager.getHome().getY() + (float)Math.sin(angle) * randomDistance;
            }

            // Create a wander task to the chosen location
            // Using lowest priority to ensure it's highly interruptible
            Task wanderTask = new WanderTask("Wandering", targetX, targetY);
            tasks.add(new TaskWithPriority(wanderTask, WANDER_PRIORITY));
        } else {
            // For non-villager entities, just wander randomly around current position
            float angle = random.nextFloat() * (float)Math.PI * 2;
            float distance = 100 + random.nextFloat() * 200;

            float targetX = entity.getX() + (float)Math.cos(angle) * distance;
            float targetY = entity.getY() + (float)Math.sin(angle) * distance;

            Task wanderTask = new WanderTask("Wandering", targetX, targetY);
            tasks.add(new TaskWithPriority(wanderTask, WANDER_PRIORITY));
        }

        return tasks;
    }

    @Override
    public String getName() {
        return "Wander";
    }
}