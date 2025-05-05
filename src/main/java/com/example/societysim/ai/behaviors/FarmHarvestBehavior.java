package com.example.societysim.ai.behaviors;


import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.ai.Behavior;
import com.example.societysim.tasks.HarvestTask;
import com.example.societysim.tasks.Task;
import com.example.societysim.tasks.TaskWithPriority;

import java.util.ArrayList;
import java.util.List;

/**
 * A behavior that makes villagers harvest ready crops from farms.
 * This is a high-priority behavior for farmers to ensure crops are harvested when ready.
 */
public class FarmHarvestBehavior implements Behavior {
    private static final int HARVEST_PRIORITY = 80; // High priority
    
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
                
                // Check if farm has ready produce
                if (farm.hasProduceReady()) {
                    try {
                        // Create harvest task
                        Task harvestTask = new HarvestTask(villager, farm);
                        tasks.add(new TaskWithPriority(harvestTask, HARVEST_PRIORITY));
                    } catch (Exception e) {
                        // Skip this farm if there's an issue creating the task
                    }
                }
            }
        }
        
        return tasks;
    }
    
    @Override
    public String getName() {
        return "Farm Harvesting";
    }
}