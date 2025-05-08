package com.example.societysim.job;

import com.example.societysim.BehaviorProvider;
import com.example.societysim.Tickable;
import com.example.societysim.ai.Behavior;
import com.example.societysim.entity.Villager;
import com.example.societysim.tasks.Task;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Represents a profession or occupation that a villager can have.
 * Each job defines what tasks the villager can perform and what buildings they interact with.
 */
public abstract class Job implements Tickable, BehaviorProvider {
    private final String title;
    private final String description;
    protected Villager assignedVillager;
    
    // Job statistics
    private int tasksCompleted = 0;
    private int experience = 0;
    private int level = 1;
    
    /**
     * Creates a job with a title and description.
     *
     * @param title the job title (e.g., "Farmer", "Baker")
     * @param description a brief description of the job's duties
     */
    public Job(String title, String description) {
        this.title = title;
        this.description = description;
    }
    
    /**
     * Assigns this job to a villager.
     *
     * @param villager the villager to assign this job to
     */
    public void assignTo(Villager villager) {
        this.assignedVillager = villager;
        onAssigned();
    }
    
    /**
     * Called when the job is assigned to a villager.
     * Override to provide job-specific initialization.
     */
    protected void onAssigned() {
        // Default implementation does nothing
    }
    
    /**
     * Called when a task related to this job is completed.
     * Used to track job statistics and experience.
     *
     * @param task the completed task
     */
    public void onTaskCompleted(Task task) {
        tasksCompleted++;
        addExperience(calculateExperienceForTask(task));
    }
    
    /**
     * Calculates experience earned for completing a task.
     * Override to provide job-specific experience calculation.
     *
     * @param task the completed task
     * @return amount of experience to award
     */
    protected int calculateExperienceForTask(Task task) {
        return 10; // Default value
    }
    
    /**
     * Adds experience to this job and handles leveling up.
     *
     * @param amount the amount of experience to add
     */
    public void addExperience(int amount) {
        experience += amount;
        
        // Check for level up (simple formula)
        int newLevel = 1 + (experience / 100);
        if (newLevel > level) {
            level = newLevel;
            onLevelUp();
        }
    }
    
    /**
     * Called when the job levels up.
     * Override to provide job-specific level-up behavior.
     */
    protected void onLevelUp() {
        // Default implementation does nothing
    }
    
    /**
     * Determines if a task is suitable for this job.
     * Each job type should implement this to filter tasks based on job responsibilities.
     *
     * @param task the task to check
     * @return true if the villager with this job should consider this task
     */
    public abstract boolean isTaskSuitable(Task task);
    
    /**
     * Creates a list of possible tasks for the villager to perform based on current game state.
     * Each job should implement this to generate job-specific tasks.
     *
     * @return a list of tasks that this job can generate
     */
    public abstract List<Task> generatePossibleTasks();
    
    /**
     * Allows the job to modify how a task is performed by the villager.
     * Can be used to apply job-specific bonuses or specializations.
     *
     * @param task the task to modify
     */
    public void modifyTask(Task task) {
        // Default implementation does nothing
    }
    
    @Override
    public void tick() {
        // Default job behavior in tick
        // Can be overridden by specific job implementations
        if (assignedVillager == null) return;
        
        // If villager has no task, try to find one
        if (assignedVillager.getTask() == null) {
            List<Task> possibleTasks = generatePossibleTasks();
            if (!possibleTasks.isEmpty()) {
                // For simplicity, pick the first available task
                //assignedVillager.assignTask(possibleTasks.get(0));
            }
        }
    }
    
    // Getters
    
    public String getTitle() {
        return title;
    }
    
    public String getDescription() {
        return description;
    }
    
    public int getTasksCompleted() {
        return tasksCompleted;
    }
    
    public int getExperience() {
        return experience;
    }
    
    public int getLevel() {
        return level;
    }
    
    public Villager getAssignedVillager() {
        return assignedVillager;
    }

    public abstract Vector4f getColor();
}