package com.example.societysim.ai.behaviors;


import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.ai.Behavior;
import com.example.societysim.tasks.PlantTask;
import com.example.societysim.tasks.Task;
import com.example.societysim.tasks.TaskWithPriority;

import java.util.ArrayList;
import java.util.List;

/**
 * A behavior that makes villagers plant seeds in empty farms.
 * This has a high priority for farmers but not as high as harvesting.
 */
public class FarmPlantBehavior implements Behavior {
    private static final int PLANT_PRIORITY = 70; // High priority, but below harvesting
    
    @Override
    public boolean shouldExecute(Entity entity) {
        // Only farmers should execute this behavior
        if (!(entity instanceof Villager)) {
            return false;
        }
        
        Villager villager = (Villager) entity;
        return "Farmer".equals(villager.getRole());
    }
    
    @Override
    public List<TaskWithPriority> getTasks(Entity entity) {
        List<TaskWithPriority> tasks = new ArrayList<>();
        
        if (!(entity instanceof Villager)) {
            return tasks;
        }
        
        Villager villager = (Villager) entity;
        
        // Find farms in the village
        for (Building building : villager.getHome().getBuildings()) {
            if (building instanceof Farm) {
                Farm farm = (Farm) building;
                
                // Check if farm can be planted
                if (farm.canPlant()) {
                    try {
                        // Create plant task if villager has seeds
                        Task plantTask = new PlantTask(villager, farm);
                        tasks.add(new TaskWithPriority(plantTask, PLANT_PRIORITY));
                    } catch (Exception e) {
                        // Skip this farm if there's an issue creating the task (likely no seeds)
                    }
                }
            }
        }
        
        return tasks;
    }
    
    @Override
    public String getName() {
        return "Farm Planting";
    }
}