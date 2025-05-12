package com.example.societysim.tasks;

import com.example.societysim.items.ItemStack;
import com.example.societysim.objects.Stone;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;

import java.util.List;

/**
 * A task for mining resources from a stone.
 * The entity must be physically present at the stone location 
 * for the duration of the task.
 */
public class MineStoneTask extends LocationalTask {
    private static final int MINING_DURATION_BASE = 80; // base ticks to complete mining
    
    private final Stone stone;
    private boolean miningComplete = false;
    private int movementAttempts = 0;
    
    /**
     * Creates a task for mining resources from a stone.
     * The task will only progress when the entity is at the stone location.
     * Mining duration varies based on stone size.
     *
     * @param entity the entity performing the mining
     * @param stone the stone to mine
     * @throws IllegalStateException if the stone can't be mined
     */
    public MineStoneTask(Entity entity, Stone stone) {
        super("Mining Stone", calculateDuration(stone), stone);
        
        this.stone = stone;
        setAssignedEntity(entity);
        
        // Validate stone can be mined
        if (!stone.isHarvestable()) {
            throw new IllegalStateException("Stone is not available for mining");
        }
    }
    
    /**
     * Legacy constructor for backward compatibility with Villager-specific code.
     *
     * @param villager the villager performing the mining
     * @param stone the stone to mine
     */
    public MineStoneTask(Villager villager, Stone stone) {
        this((Entity)villager, stone);
    }
    
    /**
     * Calculates the mining duration based on stone size.
     *
     * @param stone the stone to mine
     * @return the duration in ticks
     */
    private static int calculateDuration(Stone stone) {
        switch (stone.getSizeEnum()) {
            case SMALL:
                return MINING_DURATION_BASE / 2;        // 40 ticks
            case MEDIUM:
                return MINING_DURATION_BASE;            // 80 ticks
            case LARGE:
                return MINING_DURATION_BASE * 2;        // 160 ticks
            case BOULDER:
                return MINING_DURATION_BASE * 3;        // 240 ticks
            default:
                return MINING_DURATION_BASE;
        }
    }
    
    @Override
    public void perform(Entity entity) {
        // First ensure we're at the required location
        if (!isAtRequiredLocation(entity)) {
            // If entity has movement capability, move to stone
            if (entity instanceof Villager) {
                Villager villager = (Villager) entity;
                float stoneCenterX = stone.getX() + stone.getWidth() / 2;
                float stoneCenterY = stone.getY() + stone.getHeight() / 2;
                
                // Set the movement target
                villager.moveTo(stoneCenterX, stoneCenterY);
                
                // Apply movement immediately to avoid getting stuck
                villager.applyMovement();
                
                // Log movement attempts occasionally for debugging
                movementAttempts++;
                if (movementAttempts % 20 == 0) {
                    System.out.println("MineStoneTask: Made " + movementAttempts +
                            " movement attempts. Villager at " + villager.getX() +
                            "," + villager.getY() + ", Stone at " +
                            stone.getX() + "," + stone.getY());
                }
            }
            return; // Don't progress the task if not at the stone
        }
        
        // Reset movement attempts counter once we're at the location
        movementAttempts = 0;
        
        // Progress the task only if we're at the location
        super.perform(entity);
        
        // When task completes, mine the stone and collect resources
        if (isComplete() && !miningComplete) {
            // Mine stone
            List<ItemStack> mined = stone.mine(entity);
            
            // Add items to inventory
            if (entity.getInventory() != null) {
                for (ItemStack stack : mined) {
                    entity.getInventory().add(stack);
                    System.out.println("MineStoneTask: Mined " + stack.getCount() +
                            " " + stack.getItem().getDisplayName());
                }
            }
            
            miningComplete = true;
        }
    }
    
    @Override
    public boolean canPerform(Entity entity) {
        // Entity must have an inventory to mine
        if (entity.getInventory() == null) {
            return false;
        }
        
        // Stone must be harvestable
        return stone.isHarvestable();
    }
}