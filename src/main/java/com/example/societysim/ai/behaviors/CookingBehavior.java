package com.example.societysim.ai.behaviors;

import com.example.societysim.items.Item;

import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.ai.Behavior;
import com.example.societysim.items.WheatPlantable;
import com.example.societysim.tasks.CookingTask;
import com.example.societysim.tasks.Task;
import com.example.societysim.tasks.TaskWithPriority;

import java.util.ArrayList;
import java.util.List;

/**
 * A behavior that makes villagers cook bread in buildings.
 * This is a medium-priority behavior for bakers.
 */
public class CookingBehavior implements Behavior {
    private static final int COOK_PRIORITY = 60; // Medium priority
    
    @Override
    public boolean shouldExecute(Entity entity) {
        // Only bakers should execute this behavior
        if (!(entity instanceof Villager)) {
            return false;
        }
        
        Villager villager = (Villager) entity;
        return "Baker".equals(villager.getRole());
    }
    
    @Override
    public List<TaskWithPriority> getTasks(Entity entity) {
        List<TaskWithPriority> tasks = new ArrayList<>();
        
        if (!(entity instanceof Villager)) {
            return tasks;
        }
        
        Villager villager = (Villager) entity;
        
        // Check if villager has enough wheat for baking
        Item wheat = new WheatPlantable().getProduceItem();
        if (villager.getInventory().getCount(wheat) < 3) {
            return tasks; // Not enough wheat
        }

        // Find a building to cook in
        for (Building building : villager.getHome().getBuildings()) {
            // Any building can be used for cooking
            try {
                // Create cooking task
                Task cookingTask = new CookingTask(villager, building);
                tasks.add(new TaskWithPriority(cookingTask, COOK_PRIORITY));
                
                // Just need one cooking task
                break;
            } catch (Exception e) {
                // Skip if there's an issue creating the task
                System.err.println("Error creating cooking task: " + e.getMessage());
            }
        }
        
        return tasks;
    }
    
    @Override
    public String getName() {
        return "Cooking";
    }
}