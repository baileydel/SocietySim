package com.example.societysim.tasks;

import com.example.societysim.CalendarSystem;
import com.example.societysim.buildings.Building;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;

import java.util.ArrayList;
import java.util.List;

/**
 * A behavior that makes villagers sleep at night.
 * Sleeping replenishes stamina and is prioritized during night hours.
 */
public class SleepingBehavior implements Behavior {
    private static final int SLEEP_PRIORITY = 90; // High priority during night
    private final CalendarSystem calendar;
    
    /**
     * Creates a new sleeping behavior with reference to the calendar.
     * 
     * @param calendar the calendar system for time tracking
     */
    public SleepingBehavior(CalendarSystem calendar) {
        this.calendar = calendar;
    }
    
    @Override
    public boolean shouldExecute(Entity entity) {
        // Only villagers need to sleep
        if (!(entity instanceof Villager)) {
            return false;
        }
        
        Villager villager = (Villager) entity;
        
        // Check if it's night time (between 22:00 and 6:00)
        int hour = calendar.getHour();
        boolean isNightTime = (hour >= 22 || hour < 6);
        
        // Check if villager needs sleep (low stamina or it's deep night)
        boolean needsSleep = villager.getStamina() < 50 || (isNightTime && hour != 5);
        
        return isNightTime && needsSleep;
    }
    
    @Override
    public List<TaskWithPriority> getTasks(Entity entity) {
        List<TaskWithPriority> tasks = new ArrayList<>();
        
        if (!(entity instanceof Villager)) {
            return tasks;
        }
        
        Villager villager = (Villager) entity;
        
        // Find a building to sleep in
        Building sleepingPlace = findSleepingPlace(villager);
        
        if (sleepingPlace != null) {
            // Calculate sleep duration based on time and stamina
            int hour = calendar.getHour();
            int sleepDuration = calculateSleepDuration(hour, villager.getStamina());
            
            // Create sleeping task
            Task sleepTask = new SleepingTask(villager, sleepingPlace, sleepDuration);
            tasks.add(new TaskWithPriority(sleepTask, SLEEP_PRIORITY));
        }
        
        return tasks;
    }
    
    /**
     * Finds a suitable building for the villager to sleep in.
     * 
     * @param villager the villager seeking a place to sleep
     * @return a building to sleep in, or null if none available
     */
    private Building findSleepingPlace(Villager villager) {
        // For simplicity, return the first non-farm building
        // In a more complex system, you'd have dedicated houses or beds
        for (Building building : villager.getHome().getBuildings()) {
            if (!(building instanceof com.example.societysim.buildings.Farm)) {
                return building;
            }
        }
        
        // If no suitable building is found, return null
        return null;
    }
    
    /**
     * Calculates how long the villager should sleep based on time and stamina.
     * 
     * @param hour current hour
     * @param stamina villager's current stamina
     * @return sleep duration in ticks
     */
    private int calculateSleepDuration(int hour, double stamina) {
        // Base duration: 480 ticks = 24 game minutes
        int baseDuration = 480;
        
        // Longer duration if very tired or if it's early in the night
        if (stamina < 30) {
            baseDuration *= 1.5; // Sleep longer if very tired
        }
        
        // Shorter duration if it's almost morning
        if (hour == 5) {
            baseDuration /= 2; // Sleep less as the sun is about to rise
        }
        
        return baseDuration;
    }
    
    @Override
    public String getName() {
        return "Sleeping";
    }
}