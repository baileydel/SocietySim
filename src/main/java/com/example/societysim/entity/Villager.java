package com.example.societysim.entity;

import com.example.societysim.*;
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

    public String getRole() {
        return role;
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

    public void assignTask(Task task) {
        if (currentTask != null) currentTask.interrupt();
        this.currentTask = task;
    }

    public void interruptTask() {
        if (currentTask != null) {
            currentTask.interrupt();
            currentTask = null;
        }
    }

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

        // —— Cooking task logic ——
        if (currentTask != null) {
            boolean inHouse = false;
            for (Building b : home.getBuildings()) {
                if (!(b instanceof Farm)
                        && getX() >= b.getX() && getX() <= b.getX() + b.getWidth()
                        && getY() >= b.getY() && getY() <= b.getY() + b.getHeight()) {
                    inHouse = true;
                    break;
                }
            }
            if (!inHouse) {
                interruptTask();
            } else {
                currentTask.tick();
                if (currentTask.isComplete()) currentTask = null;
            }
            return;
        }

        // —— Movement ——
        double dx = targetX - getX();
        double dy = targetY - getY();
        double dist = Math.hypot(dx, dy);
        if (dist < getSpeed()) {
            setPosition(targetX, targetY);
            pickNewTarget();
        } else {
            applyMovement();
        }

        // —— Stats decay ——
        hunger = Math.min(100, hunger + 0.01);
        stamina = Math.max(0, stamina - 0.02);
        happiness = Math.max(0, happiness - 0.005);

        // —— Farm and baking logic ——
        for (Building b : home.getBuildings()) {
            if (!(b instanceof Farm)
                    && getX() >= b.getX() && getX() <= b.getX() + b.getWidth()
                    && getY() >= b.getY() && getY() <= b.getY() + b.getHeight()) {
                // try consume wheat and start cooking
                Item wheat = new WheatPlantable().getProduceItem();
                if (getInventory().remove(wheat, 3) == 3) {
                    // assignTask(new CookingTask(this));
                    return;
                }
            }
            if (b instanceof Farm) {
                Farm farm = (Farm) b;
                if (harvestFarm(farm) == null) {
                    Item seed = farm.getCropType().getSeedItem();
                    int needed = farm.getCropType().getSeedsPerBatch();
                    if (getInventory().getCount(seed) >= needed) {
                        getInventory().remove(seed, needed);
                        farm.plant(1);
                    }
                }
                break;
            }
        }
    }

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
        }
    }
}
