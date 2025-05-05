package com.example.societysim.tasks;

import com.example.societysim.items.IPlantable;
import com.example.societysim.items.Item;
import com.example.societysim.buildings.Farm;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;

/**
 * A task for planting seeds in a farm.
 * The entity must have the required seeds in their inventory
 * and must be physically present at the farm location.
 * Updated to work with any Entity type and to handle movement better.
 */
public class PlantTask extends LocationalTask {
    private static final int PLANT_DURATION = 100; // ticks to complete planting

    private final Farm farm;
    private final int batchesToPlant;
    private boolean seedsRemoved = false;
    private boolean plantingComplete = false;
    private int movementAttempts = 0;

    /**
     * Creates a task for planting seeds in a farm.
     * Seeds are only removed from inventory when the task starts progressing,
     * which requires the entity to be at the farm location.
     *
     * @param villager the villager performing the planting (kept for backward compatibility)
     * @param farm the farm to plant in
     * @param batches number of batches to plant
     * @throws IllegalStateException if the actor lacks required seeds or farm can't be planted
     */
    public PlantTask(Villager villager, Farm farm, int batches) {
        super("Planting Seeds", PLANT_DURATION, farm);

        if (batches <= 0) {
            throw new IllegalArgumentException("Must plant at least one batch");
        }

        this.farm = farm;
        this.batchesToPlant = batches;
        setAssignedEntity(villager);

        // Validate farm can be planted
        if (!farm.canPlant()) {
            throw new IllegalStateException("Farm is not ready for planting");
        }

        // Validate actor has enough seeds (but don't remove them yet!)
        IPlantable cropType = farm.getCropType();
        Item seedItem = cropType.getSeedItem();
        int seedsNeeded = cropType.getSeedsPerBatch() * batches;

        if (villager.getInventory().getCount(seedItem) < seedsNeeded) {
            throw new IllegalStateException(
                    "Not enough " + seedItem.getDisplayName() +
                            " to plant (need " + seedsNeeded + ")"
            );
        }
    }

    /**
     * Creates a task for planting a single batch of seeds.
     */
    public PlantTask(Villager villager, Farm farm) {
        this(villager, farm, 1);
    }

    @Override
    public void perform(Entity entity) {
        // First ensure we're at the required location
        if (!isAtRequiredLocation(entity)) {
            // If entity has movement capability, move to farm
            if (entity instanceof Villager) {
                Villager villager = (Villager) entity;
                float farmCenterX = farm.getX() + farm.getWidth() / 2;
                float farmCenterY = farm.getY() + farm.getHeight() / 2;

                // Set the movement target
                villager.moveTo(farmCenterX, farmCenterY);

                // Apply movement immediately to avoid getting stuck
                villager.applyMovement();

                // Log movement attempts occasionally for debugging
                movementAttempts++;
                if (movementAttempts % 20 == 0) {
                    System.out.println("PlantTask: Made " + movementAttempts +
                            " movement attempts. Villager at " + villager.getX() +
                            "," + villager.getY() + ", Farm at " +
                            farm.getX() + "," + farm.getY());
                }
            }
            return; // Don't progress the task if not at the farm
        }

        // Reset movement attempts counter once we're at the location
        movementAttempts = 0;

        // When we first start working (and are at the location), remove seeds
        if (!seedsRemoved && progress == 0 && entity.getInventory() != null) {
            IPlantable cropType = farm.getCropType();
            Item seedItem = cropType.getSeedItem();
            int seedsNeeded = cropType.getSeedsPerBatch() * batchesToPlant;

            int removed = entity.getInventory().remove(seedItem, seedsNeeded);
            if (removed < seedsNeeded) {
                // This shouldn't happen if we validated properly in constructor,
                // but return seeds and interrupt task if it does
                entity.getInventory().add(seedItem, removed);
                interrupt();
                return;
            }

            seedsRemoved = true;
            System.out.println("PlantTask: Removed " + seedsNeeded + " " +
                    seedItem.getDisplayName() + " from inventory");
        }

        // Progress the task (only if we're at the location and have removed seeds)
        if (seedsRemoved) {
            super.perform(entity);
        }

        // When task completes, plant the seeds
        if (isComplete() && !plantingComplete) {
            farm.plant(batchesToPlant);
            plantingComplete = true;
            System.out.println("PlantTask: Successfully planted " + batchesToPlant +
                    " batches in farm at " + farm.getX() + "," + farm.getY());
        }
    }

    @Override
    public void interrupt() {
        // If seeds were removed but planting wasn't completed,
        // return the seeds to the inventory
        if (seedsRemoved && !plantingComplete) {
            Entity entity = getAssignedEntity();
            if (entity != null && entity.getInventory() != null) {
                IPlantable cropType = farm.getCropType();
                Item seedItem = cropType.getSeedItem();
                int seedsNeeded = cropType.getSeedsPerBatch() * batchesToPlant;

                // Return seeds to inventory
                entity.getInventory().add(seedItem, seedsNeeded);
                System.out.println("PlantTask interrupted: Returned " + seedsNeeded +
                        " " + seedItem.getDisplayName() + " to inventory");
            }
        }

        super.interrupt();
    }

    @Override
    public boolean canPerform(Entity entity) {
        // Entity must have an inventory
        if (entity.getInventory() == null) {
            return false;
        }

        // Farm must be ready for planting
        if (!farm.canPlant()) {
            return false;
        }

        // Check if entity has enough seeds
        IPlantable cropType = farm.getCropType();
        Item seedItem = cropType.getSeedItem();
        int seedsNeeded = cropType.getSeedsPerBatch() * batchesToPlant;

        return entity.getInventory().getCount(seedItem) >= seedsNeeded;
    }
}