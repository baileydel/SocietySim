package com.example.societysim.entity;

import com.example.societysim.*;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.Camera;
import com.example.societysim.job.Job;
import com.example.societysim.tasks.HarvestTask;
import com.example.societysim.tasks.PlantTask;
import com.example.societysim.tasks.Task;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.Random;

/**
 * Villager entity: walks, farms, bakes, and tracks stats.
 * Inherits basic movement, inventory, and path history from Entity.
 */
public class Villager extends Entity {
    // Movement bounds & visual size
    private final double minX, minY, maxX, maxY;
    private final double size;
    private final Random random = new Random();

    private Task currentTask = null;

    // Home village & role
    private final Village home;
    private String role;

    private Job currentJob;

    // Stats & status
    private boolean alive = true;
    private int age = 0;
    private double health = 100, hunger = 0, stamina = 100, happiness = 100;

    public Villager(Village home, double size) {
        super(0, 0);
        this.home = home;
        this.size = size;
        this.role = "Peasant"; // default role

        this.minX = home.getX();
        this.minY = home.getY();
        this.maxX = home.getX() + home.getSize();
        this.maxY = home.getY() + home.getSize();

        // start somewhere random within village bounds
        double startX = minX + random.nextDouble() * (maxX - minX - size);
        double startY = minY + random.nextDouble() * (maxY - minY - size);
        setPosition(startX, startY);
        setSpeed(1.2);
        pickNewTarget();
    }

    /**
     * Assign a role such as "Farmer".
     */
    public void setRole(String role) {
        this.role = role;
    }

    /**
     * Gets the current job title of this villager.
     *
     * @return the job title, or "Unemployed" if no job is assigned
     */
    public String getRole() {
        return currentJob != null ? currentJob.getTitle() : "Unemployed";
    }

    /**
     * Sets the villager's job.
     * This will replace any existing job.
     *
     * @param job the new job to assign
     */
    public void setJob(Job job) {
        // Clean up existing job if any
        if (currentJob != null) {
            currentJob = null;
        }

        // Assign new job
        this.currentJob = job;
        if (job != null) {
            job.assignTo(this);
        }
    }


    /**
     * Gets the villager's current job.
     *
     * @return the current job, or null if none
     */
    public Job getCurrentJob() {
        return currentJob;
    }

    public int getAge() {
        return age;
    }

    public double getSize() {
        return size;
    }

    public double getAgeYears() {
        return age / 525600.0;
    }

    public boolean isAlive() {
        return alive;
    }

    public double getHealth() {
        return health;
    }

    public double getHunger() {
        return hunger;
    }

    public double getStamina() {
        return stamina;
    }

    public double getHappiness() {
        return happiness;
    }



    /**
     * Attempts to assign a planting task to this villager at the specified farm.
     * Will check if the farm can be planted and if the villager has seeds.
     * The villager must be physically at the farm location for the task to progress.
     *
     * @param farm the farm to plant at
     * @return true if the task was assigned successfully
     */
    public boolean plantAtFarm(Farm farm) {
        try {
            // Check if farm can be planted
            if (!farm.canPlant()) {
                return false;
            }

            // Check if villager has enough seeds
            IPlantable cropType = farm.getCropType();
            Item seedItem = cropType.getSeedItem();
            int seedsNeeded = cropType.getSeedsPerBatch();

            if (getInventory().getCount(seedItem) < seedsNeeded) {
                return false;
            }

            // Create and assign the task
            PlantTask task = new PlantTask(this, farm);
            assignTask(task);
            return true;
        } catch (Exception e) {
            // Task couldn't be created
            return false;
        }
    }

    /**
     * Attempts to assign a harvesting task to this villager at the specified farm.
     * Will check if the farm has produce ready to harvest.
     * The villager must be physically at the farm location for the task to progress.
     *
     * @param farm the farm to harvest from
     * @return true if the task was assigned successfully
     */
    public boolean harvestFromFarm(Farm farm) {
        try {
            // Check if farm has produce to harvest
            if (!farm.hasProduceReady()) {
                return false;
            }

            // Create and assign the task
            HarvestTask task = new HarvestTask(this, farm);
            assignTask(task);
            return true;
        } catch (Exception e) {
            // Task couldn't be created
            return false;
        }
    }

    /**
     * Determines if this villager can plant at the given farm by checking
     * if they have the required seeds and the farm is in a plantable state.
     *
     * @param farm the farm to check
     * @return true if the villager can plant
     */
    public boolean canPlantAtFarm(Farm farm) {
        // Check if farm can be planted
        if (!farm.canPlant()) {
            return false;
        }

        // Check if villager has enough seeds
        IPlantable cropType = farm.getCropType();
        Item seedItem = cropType.getSeedItem();
        int seedsNeeded = cropType.getSeedsPerBatch();

        return getInventory().getCount(seedItem) >= seedsNeeded;
    }

    /**
     * Determines if this villager can harvest from the given farm by checking
     * if there's produce ready to harvest.
     *
     * @param farm the farm to check
     * @return true if the villager can harvest
     */
    public boolean canHarvestFromFarm(Farm farm) {
        return farm.hasProduceReady();
    }

    /**
     * Automatically determines and assigns the appropriate farm task based on
     * the farm's state, the villager's inventory, and the current farm task mode.
     * Only assigns tasks if the villager is actually at the farm location.
     *
     * @param farm the farm to work on
     * @return true if any task was assigned
     */
    public boolean workAtFarm(Farm farm) {
        // Only assign tasks if we're actually at the farm
        if (!isAtBuilding(farm)) {
            return false;
        }

        // Check the current farm task mode
        if (GameApp.getFarmTaskMode() == GameApp.FarmTaskMode.PLANT_ONLY) {
            // Plant only if possible
            return canPlantAtFarm(farm) && plantAtFarm(farm);
        }
        else if (GameApp.getFarmTaskMode() == GameApp.FarmTaskMode.HARVEST_ONLY) {
            // Harvest only if possible
            return canHarvestFromFarm(farm) && harvestFromFarm(farm);
        }
        else {
            // AUTO mode - first try to harvest, then plant
            if (canHarvestFromFarm(farm)) {
                return harvestFromFarm(farm);
            }

            if (canPlantAtFarm(farm)) {
                return plantAtFarm(farm);
            }
        }

        // No tasks could be assigned
        return false;
    }

    /**
     * Legacy method for direct harvesting without using tasks.
     * This should be replaced with task-based harvesting.
     */
    public ItemStack harvestFarm(Farm farm) {
        // attempt harvest
        ItemStack produce = farm.harvestProduce(1);
        if (produce != null) {
            getInventory().add(produce);
            ItemStack seeds = farm.harvestSeeds(1);
            if (seeds != null) getInventory().add(seeds);
        }
        return produce;
    }

    /**
     * Assigns a task to this villager, interrupting any current task.
     * If the villager has a job, the job will modify the task as appropriate.
     */
    public void assignTask(Task task) {
        if (currentTask != null) currentTask.interrupt();

        // Set this villager as assigned to the task
        task.setAssignedVillager(this);

        // Allow job to modify task if applicable
        if (currentJob != null) {
            currentJob.modifyTask(task);
        }

        this.currentTask = task;
    }

    /**
     * Interrupts the current task if any.
     */
    public void interruptTask() {
        if (currentTask != null) {
            currentTask.interrupt();
            currentTask = null;
        }
    }

    /**
     * Gets the current task if any.
     */
    public Task getTask() {
        return currentTask;
    }

    /**
     * Pick a new random target within bounds.
     */
    private void pickNewTarget() {
        double tx = minX + random.nextDouble() * (maxX - minX - size);
        double ty = minY + random.nextDouble() * (maxY - minY - size);
        moveTo(tx, ty);
    }

    @Override
    public void tick() {
        if (!alive) return;
        age++;

        if (currentJob != null) {
            currentJob.tick();
        }

        // —— Task logic ——
        if (currentTask != null) {
            // Check if task has location requirements
            if (currentTask.hasRequiredLocation()) {
                // Task will handle internal progress only when at location
                currentTask.tick();

                if (currentTask.isComplete()) {
                    currentTask = null;
                    // Pick a new target after task completes
                    pickNewTarget();
                }

                // Continue movement if not at required location
                if (!currentTask.isAtRequiredLocation(this)) {
                    applyMovement();
                }
            } else {
                // Non-locational task, just progress it
                currentTask.tick();
                if (currentTask.isComplete()) {
                    currentTask = null;
                }
            }

            // Skip other behaviors while task is active
            if (currentTask != null) {
                return;
            }
        }

        // —— Movement ——
        double dx = targetX - getX();
        double dy = targetY - getY();
        double dist = Math.hypot(dx, dy);
        if (dist < getSpeed()) {
            setPosition(targetX, targetY);

            // If arrived at a destination, check for possible farm tasks
            checkForFarmTasks();

            // If no task assigned and reached destination, pick new target
            if (currentTask == null) {
                pickNewTarget();
            }
        } else {
            applyMovement();
        }

        // —— Stats decay ——
        hunger = Math.min(100, hunger + 0.01);
        stamina = Math.max(0, stamina - 0.02);
        happiness = Math.max(0, happiness - 0.005);

        // Check for other building interactions (non-farm)
        checkForCookingOpportunity();
    }

    /**
     * Check if we're at a farm and can perform any farm tasks.
     */
    private void checkForFarmTasks() {
        for (Building b : home.getBuildings()) {
            if (b instanceof Farm && isAtBuilding(b)) {
                Farm farm = (Farm) b;

                // Try to assign appropriate farm task if we don't have one
                if (currentTask == null) {
                    workAtFarm(farm);
                }

                // Farm task was assigned, no need to check other buildings
                if (currentTask != null) {
                    break;
                }
            }
        }
    }

    /**
     * Check if we're at a cooking building and can cook.
     */
    private void checkForCookingOpportunity() {
        for (Building b : home.getBuildings()) {
            if (!(b instanceof Farm) && isAtBuilding(b)) {
                // try consume wheat and start cooking
                Item wheat = new WheatPlantable().getProduceItem();
                if (getInventory().getCount(wheat) >= 3) {
                    // Start cooking task
                    try {
                        com.example.societysim.tasks.CookingTask cookingTask =
                                new com.example.societysim.tasks.CookingTask(this, b);
                        assignTask(cookingTask);
                        return;
                    } catch (Exception e) {
                        // Failed to create cooking task, continue normal behavior
                    }
                }
            }
        }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY, Camera camera) {
        // Convert screen coordinates to world coordinates
        double worldX = camera.screenToWorldX(mouseX);
        double worldY = camera.screenToWorldY(mouseY);

        // Calculate distance from center of villager circle
        double centerX = x + size / 2;
        double centerY = y + size / 2;
        double distance = Math.hypot(worldX - centerX, worldY - centerY);

        // Is the mouse within the circle?
        return distance <= size / 2;
    }

    /**
     * ITooltipProvider implementation:
     * Create a detailed tooltip for this villager.
     */
    @Override
    public Tooltip createTooltip(double mouseX, double mouseY) {
        Tooltip tooltip = new Tooltip(mouseX + 10, mouseY);

        // Basic info
        tooltip.addLine("Villager");
        tooltip.addLine("Role: " + role);

        // Task info
        if (currentTask != null) {
            tooltip.addLine("Task: " + currentTask.getName());
            tooltip.addLine(String.format("Progress: %.1f%%",
                    currentTask.getProgressFraction() * 100));

            // Location task status
            if (currentTask.hasRequiredLocation()) {
                if (currentTask.isAtRequiredLocation(this)) {
                    tooltip.addLine("At required location");
                } else {
                    tooltip.addLine("Moving to required location");
                }
            }
        } else {
            tooltip.addLine("Idle");
        }

        // Stats (optional - can be omitted for a more concise tooltip)
        tooltip.addLine(String.format("Health: %.0f%%", health));
        tooltip.addLine(String.format("Hunger: %.0f%%", hunger));

        return tooltip;
    }

    /**
     * Checks if this villager is at the specified building.
     */
    public boolean isAtBuilding(Building building) {
        return getX() >= building.getX()
                && getX() <= building.getX() + building.getWidth()
                && getY() >= building.getY()
                && getY() <= building.getY() + building.getHeight();
    }

    @Override
    public void render(GraphicsContext gc) {
        if (!alive) return;

        renderFuturePath(gc);
        // draw villager
        gc.setFill(Color.SANDYBROWN);
        gc.fillOval(getX(), getY(), size, size);

        // draw progress bar if busy
        if (currentTask != null) {
            double barW = size;
            double barH = 4;
            double frac = currentTask.getProgressFraction();
            gc.setFill(Color.GRAY);
            gc.fillRect(getX(), getY() - barH - 2, barW, barH);
            gc.setFill(Color.LIMEGREEN);
            gc.fillRect(getX(), getY() - barH - 2, barW * frac, barH);

            // Draw task name above villager
            gc.setFill(Color.WHITE);
            gc.fillText(currentTask.getName(), getX(), getY() - barH - 6);
        }
    }
}