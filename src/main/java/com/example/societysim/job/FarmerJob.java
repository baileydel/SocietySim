package com.example.societysim.job;

import com.example.societysim.ai.Behavior;
import com.example.societysim.ai.behaviors.AggressiveFarmingBehavior;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.items.IPlantable;
import com.example.societysim.items.Item;
import com.example.societysim.items.WheatPlantable;
import com.example.societysim.tasks.HarvestTask;
import com.example.societysim.tasks.PlantTask;
import com.example.societysim.tasks.Task;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The Farmer job. Farmers take care of farms by planting seeds and harvesting crops.
 * They gain experience from successful farming tasks and become more efficient over time.
 */
public class FarmerJob extends Job {
    private final Village village;
    private final Random random = new Random();
    
    // Efficiency bonuses that increase with level
    private double plantingSpeedBonus = 0.0;
    private double harvestingSpeedBonus = 0.0;
    private double seedYieldBonus = 0.0;
    
    // Task search cooldown
    private int taskSearchCooldown = 0;
    
    /**
     * Creates a new Farmer job in the specified village.
     * 
     * @param village the village where this farmer works
     */
    public FarmerJob(Village village) {
        super("Farmer", "Tends to crops by planting seeds and harvesting produce");
        this.village = village;
    }
    
    @Override
    protected void onAssigned() {
        // Give starting equipment to new farmers
        if (assignedVillager != null) {
            // Check if villager already has seeds
            boolean hasSeeds = false;
            for (var stack : assignedVillager.getInventory().getStacks()) {
                if (stack.getItem().getId().contains("seed")) {
                    hasSeeds = true;
                    break;
                }
            }
            
            // If no seeds, provide starter seeds
            if (!hasSeeds) {
                assignedVillager.getInventory().add(
                    new WheatPlantable().getSeedItem(), 3);
            }
        }
    }
    
    @Override
    public boolean isTaskSuitable(Task task) {
        // Farmers should handle planting and harvesting tasks
        return (task instanceof PlantTask || task instanceof HarvestTask);
    }
    
    @Override
    public List<Task> generatePossibleTasks() {
        List<Task> tasks = new ArrayList<>();
        
        // Only search for tasks periodically to avoid constant task generation
        if (taskSearchCooldown > 0) {
            taskSearchCooldown--;
            return tasks;
        }
        
        // Reset cooldown (try to find a new task every 60 ticks)
        taskSearchCooldown = 60;
        
        if (assignedVillager == null) return tasks;
        
        // Find farms in the village
        for (Building building : village.getBuildings()) {
            if (building instanceof Farm) {
                Farm farm = (Farm) building;
                
                // Check for available farm work
                if (farm.hasProduceReady()) {
                    // Try to create a harvest task
                    try {
                        HarvestTask harvestTask = new HarvestTask(assignedVillager, farm);
                        tasks.add(harvestTask);
                    } catch (Exception e) {
                        // Can't create harvest task, skip
                    }
                } else if (farm.canPlant()) {
                    // Check if farmer has seeds
                    IPlantable cropType = farm.getCropType();
                    Item seedItem = cropType.getSeedItem();
                    int seedsNeeded = cropType.getSeedsPerBatch();
                    
                    if (assignedVillager.getInventory().getCount(seedItem) >= seedsNeeded) {
                        // Try to create a plant task
                        try {
                            PlantTask plantTask = new PlantTask(assignedVillager, farm);
                            tasks.add(plantTask);
                        } catch (Exception e) {
                            // Can't create plant task, skip
                        }
                    }
                }
            }
        }
        
        return tasks;
    }
    
    @Override
    public void modifyTask(Task task) {
        // Apply job-level bonuses to tasks
        if (task instanceof PlantTask) {
            // Planting tasks complete faster with higher level
            int duration = task.getDuration();
            int reduction = (int)(duration * plantingSpeedBonus);
            task.setDuration(duration - reduction);
        } else if (task instanceof HarvestTask) {
            // Harvesting tasks complete faster with higher level
            int duration = task.getDuration();
            int reduction = (int)(duration * harvestingSpeedBonus);
            task.setDuration(duration - reduction);
        }
    }
    
    @Override
    protected void onLevelUp() {
        // Improve farming abilities with each level
        plantingSpeedBonus = Math.min(0.5, 0.05 * getLevel()); // Up to 50% faster planting
        harvestingSpeedBonus = Math.min(0.5, 0.05 * getLevel()); // Up to 50% faster harvesting
        seedYieldBonus = Math.min(0.3, 0.03 * getLevel()); // Up to 30% more seeds
        
        // Notify the villager of level up
        if (assignedVillager != null) {
            System.out.println(assignedVillager + " has improved at farming! (Level " + getLevel() + ")");
        }
    }
    
    @Override
    protected int calculateExperienceForTask(Task task) {
        // Different tasks give different amounts of experience
        if (task instanceof PlantTask) {
            return 5; // Planting gives less experience
        }
        else if (task instanceof HarvestTask) {
            return 15; // Harvesting gives more experience
        }
        return super.calculateExperienceForTask(task);
    }
    
    @Override
    public void tick() {
        super.tick();
        
        // Additional farmer-specific behavior
        if (assignedVillager == null) return;
        
        // If villager is idle, have them wander to farms occasionally
        if (assignedVillager.getTask() == null && random.nextInt(100) < 5) {
            // Find a random farm to visit
            List<Farm> farms = new ArrayList<>();
            for (Building building : village.getBuildings()) {
                if (building instanceof Farm) {
                    farms.add((Farm) building);
                }
            }
            
            if (!farms.isEmpty()) {
                Farm farm = farms.get(random.nextInt(farms.size()));
                // Move to a random position within the farm
                double farmCenterX = farm.getX() + farm.getWidth() / 2;
                double farmCenterY = farm.getY() + farm.getHeight() / 2;
                double offsetX = (random.nextDouble() - 0.5) * farm.getWidth() * 0.6;
                double offsetY = (random.nextDouble() - 0.5) * farm.getHeight() * 0.6;
                assignedVillager.moveTo(farmCenterX + offsetX, farmCenterY + offsetY);
            }
        }
    }

    @Override
    public List<Behavior> getAllBehaviors() {
        return List.of(new AggressiveFarmingBehavior());
    }

    @Override
    public Vector4f getColor() {
        return new Vector4f(0.133f, 0.545f, 0.133f, 1.0f);
    }

    // Additional getters for farmer-specific bonuses
    
    public double getPlantingSpeedBonus() {
        return plantingSpeedBonus;
    }
    
    public double getHarvestingSpeedBonus() {
        return harvestingSpeedBonus;
    }
    
    public double getSeedYieldBonus() {
        return seedYieldBonus;
    }
}