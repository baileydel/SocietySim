package com.example.societysim.tasks;

import com.example.societysim.objects.Tree;
import com.example.societysim.items.ItemStack;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;

import java.util.List;

/**
 * A task for harvesting resources from a tree.
 * The entity must be physically present at the tree location 
 * for the duration of the task.
 */
public class HarvestTreeTask extends LocationalTask {
    private static final int HARVEST_DURATION = 60; // ticks to complete harvesting
    
    private final Tree tree;
    private boolean harvestComplete = false;
    private int movementAttempts = 0;
    
    /**
     * Creates a task for harvesting resources from a tree.
     * The task will only progress when the entity is at the tree location.
     *
     * @param entity the entity performing the harvesting
     * @param tree the tree to harvest from
     * @throws IllegalStateException if the tree can't be harvested
     */
    public HarvestTreeTask(Entity entity, Tree tree) {
        super("Harvesting Tree", HARVEST_DURATION, tree);
        
        this.tree = tree;
        setAssignedEntity(entity);
        
        // Validate tree can be harvested
        if (!tree.isHarvestable()) {
            throw new IllegalStateException("Tree is not ready for harvesting");
        }
    }
    
    /**
     * Legacy constructor for backward compatibility with Villager-specific code.
     *
     * @param villager the villager performing the harvesting
     * @param tree the tree to harvest from
     */
    public HarvestTreeTask(Villager villager, Tree tree) {
        this((Entity)villager, tree);
    }
    
    @Override
    public void perform(Entity entity) {
        // First ensure we're at the required location
        if (!isAtRequiredLocation(entity)) {
            // If entity has movement capability, move to tree
            if (entity instanceof Villager) {
                Villager villager = (Villager) entity;
                float treeCenterX = tree.getX() + tree.getWidth() / 2;
                float treeCenterY = tree.getY() + tree.getHeight() / 2;
                
                // Set the movement target
                villager.moveTo(treeCenterX, treeCenterY);
                
                // Apply movement immediately to avoid getting stuck
                villager.applyMovement();
                
                // Log movement attempts occasionally for debugging
                movementAttempts++;
                if (movementAttempts % 20 == 0) {
                    System.out.println("HarvestTreeTask: Made " + movementAttempts +
                            " movement attempts. Villager at " + villager.getX() +
                            "," + villager.getY() + ", Tree at " +
                            tree.getX() + "," + tree.getY());
                }
            }
            return; // Don't progress the task if not at the tree
        }
        
        // Reset movement attempts counter once we're at the location
        movementAttempts = 0;
        
        // Progress the task only if we're at the location
        super.perform(entity);
        
        // When task completes, harvest the tree and collect resources
        if (isComplete() && !harvestComplete) {
            // Harvest tree
            List<ItemStack> harvested = tree.harvest(entity);
            
            // Add items to inventory
            if (entity.getInventory() != null) {
                for (ItemStack stack : harvested) {
                    entity.getInventory().add(stack);
                    System.out.println("HarvestTreeTask: Harvested " + stack.getCount() +
                            " " + stack.getItem().getDisplayName());
                }
            }
            
            harvestComplete = true;
        }
    }
    
    @Override
    public boolean canPerform(Entity entity) {
        // Entity must have an inventory to harvest
        if (entity.getInventory() == null) {
            return false;
        }
        
        // Tree must be harvestable
        return tree.isHarvestable();
    }
}