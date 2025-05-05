package com.example.societysim.job;

import com.example.societysim.ai.Behavior;
import com.example.societysim.ai.behaviors.CookingBehavior;
import com.example.societysim.items.Item;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Village;
import com.example.societysim.items.WheatPlantable;
import com.example.societysim.tasks.CookingTask;
import com.example.societysim.tasks.Task;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The Baker job. Bakers convert wheat into bread at buildings.
 * They gain experience from successful baking tasks and become more efficient over time.
 */
public class BakerJob extends Job {
    private final Village village;
    private final Random random = new Random();
    
    // Efficiency bonuses that increase with level
    private double bakingSpeedBonus = 0.0;
    private double wheatEfficiencyBonus = 0.0;
    private double breadQualityBonus = 0.0;
    
    // Task search cooldown
    private int taskSearchCooldown = 0;
    
    /**
     * Creates a new Baker job in the specified village.
     * 
     * @param village the village where this baker works
     */
    public BakerJob(Village village) {
        super("Baker", "Bakes bread from wheat to feed the village");
        this.village = village;
    }
    
    @Override
    protected void onAssigned() {
        // Bakers don't need special starting equipment
    }
    
    @Override
    public boolean isTaskSuitable(Task task) {
        // Bakers should handle cooking tasks
        return (task instanceof CookingTask);
    }
    
    @Override
    public List<Task> generatePossibleTasks() {
        List<Task> tasks = new ArrayList<>();
        
        // Only search for tasks periodically
        if (taskSearchCooldown > 0) {
            taskSearchCooldown--;
            return tasks;
        }
        
        // Reset cooldown
        taskSearchCooldown = 60;
        
        if (assignedVillager == null) return tasks;
        
        // Find buildings suitable for baking (non-farm buildings)
        for (Building building : village.getBuildings()) {
            if (!(building instanceof com.example.societysim.buildings.Farm)) {
                // Check if villager has enough wheat for baking
                Item wheat = new WheatPlantable().getProduceItem();
                if (assignedVillager.getInventory().getCount(wheat) >= 3) {
                    // Try to create a cooking task
                    try {
                        CookingTask cookingTask = new CookingTask(assignedVillager, building);
                        tasks.add(cookingTask);
                    } catch (Exception e) {
                        // Can't create cooking task, skip
                    }
                }
            }
        }
        
        return tasks;
    }
    
    @Override
    public void modifyTask(Task task) {
        // Apply job-level bonuses to tasks
        if (task instanceof CookingTask) {
            // Baking tasks complete faster with higher level
            int duration = task.getDuration();
            int reduction = (int)(duration * bakingSpeedBonus);
            task.setDuration(duration - reduction);
            
            // At higher levels, bread quality is better (would need implementation in CookingTask)
        }
    }
    
    @Override
    protected void onLevelUp() {
        // Improve baking abilities with each level
        bakingSpeedBonus = Math.min(0.5, 0.05 * getLevel()); // Up to 50% faster baking
        wheatEfficiencyBonus = Math.min(0.25, 0.025 * getLevel()); // Up to 25% better wheat efficiency
        breadQualityBonus = Math.min(0.5, 0.05 * getLevel()); // Up to 50% better bread quality
        
        // Notify the villager of level up
        if (assignedVillager != null) {
            System.out.println(assignedVillager + " has improved at baking! (Level " + getLevel() + ")");
        }
    }
    
    @Override
    protected int calculateExperienceForTask(Task task) {
        // Baking gives a fixed amount of experience
        if (task instanceof CookingTask) {
            return 20; // Baking is a skilled task
        }
        return super.calculateExperienceForTask(task);
    }
    
    @Override
    public void tick() {
        super.tick();
        
        // Additional baker-specific behavior
        if (assignedVillager == null) return;
        
        // If villager is idle, have them wander to houses occasionally
        if (assignedVillager.getTask() == null && random.nextInt(100) < 5) {
            // Find a non-farm building to visit
            List<Building> buildings = new ArrayList<>();
            for (Building building : village.getBuildings()) {
                if (!(building instanceof com.example.societysim.buildings.Farm)) {
                    buildings.add(building);
                }
            }
            
            if (!buildings.isEmpty()) {
                Building building = buildings.get(random.nextInt(buildings.size()));
                // Move to a random position within the building
                double buildingCenterX = building.getX() + building.getWidth() / 2;
                double buildingCenterY = building.getY() + building.getHeight() / 2;
                double offsetX = (random.nextDouble() - 0.5) * building.getWidth() * 0.6;
                double offsetY = (random.nextDouble() - 0.5) * building.getHeight() * 0.6;
                assignedVillager.moveTo(buildingCenterX + offsetX, buildingCenterY + offsetY);
            }
        }
    }

    @Override
    public Vector4f getColor() {
        return new Vector4f(0.133f, 0.545f, 0.133f, 1.0f);
    }

    // Additional getters for baker-specific bonuses
    
    public double getBakingSpeedBonus() {
        return bakingSpeedBonus;
    }
    
    public double getWheatEfficiencyBonus() {
        return wheatEfficiencyBonus;
    }
    
    public double getBreadQualityBonus() {
        return breadQualityBonus;
    }

    @Override
    public List<Behavior> getAllBehaviors() {
        return List.of(new CookingBehavior());
    }
}