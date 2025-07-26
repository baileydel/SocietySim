package com.example.societysim.tasks;

import com.example.societysim.buildings.Building;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.engine.CalendarSystem;
import com.example.societysim.world.Area;

/**
 * A task for sleeping in a building at night.
 * Sleeping restores stamina and happiness while consuming time.
 */
public class SleepingTask extends LocationalTask {
    private static final double STAMINA_RESTORE_RATE = 0.2; // Stamina points per tick
    private static final double HAPPINESS_RESTORE_RATE = 0.05; // Happiness points per tick
    
    private final Villager villager;
    private boolean isResting = false;
    private final CalendarSystem calendar;
    
    /**
     * Creates a new sleeping task.
     *
     * @param villager the villager who needs sleep
     * @param building the building to sleep in
     * @param duration how long to sleep in ticks
     */
    public SleepingTask(CalendarSystem calender, Villager villager, Building building, int duration) {
        super("Sleeping", duration, building);
        this.villager = villager;
        this.calendar = calender;
        setAssignedEntity(villager);
    }
    
    @Override
    public void perform(Entity entity) {
        // Ensure we're at the required location
        if (!isAtRequiredLocation(entity)) {
            // Move toward the building
            if (entity instanceof Villager) {
                Villager villager = (Villager) entity;
                Area building = getRequiredBuilding();
                float buildingCenterX = building.getX() + building.getWidth() / 2;
                float buildingCenterY = building.getY() + building.getHeight() / 2;
                villager.moveTo(buildingCenterX, buildingCenterY);
            }
            return; // Don't progress the task if not at the building
        }
        
        // Start resting when we reach the location
        if (!isResting) {
            isResting = true;

        }
        
        // Normal task progression
        super.perform(entity);

        if (entity instanceof Villager) {
            Villager villager = (Villager) entity;
            // Formula to restore stamina based on progress
            double happinessToRestore = HAPPINESS_RESTORE_RATE;


            villager.increaseHappiness(happinessToRestore);
        }
    }
    
    @Override
    public boolean canPerform(Entity entity) {
        // Only villagers can sleep
        return entity instanceof Villager
                && (calendar.getHour() >= 22 || calendar.getHour() < 6);
    }
    
    /**
     * Gets a description of the current state of the sleeping task.
     *
     * @return a description of the sleeping state
     */
    public String getStateDescription() {
        if (!isResting) {
            return "Moving to bed";
        } else {
            double progress = getProgressFraction() * 100;
            return String.format("Sleeping (%.0f%%)", progress);
        }
    }
}