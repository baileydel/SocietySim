package com.example.societysim.ai.behaviors;

import com.example.societysim.ai.Behavior;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.objects.Stone;
import com.example.societysim.tasks.MineStoneTask;
import com.example.societysim.tasks.TaskWithPriority;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A behavior that makes villagers mine stones when they are available.
 * This is a medium-priority behavior.
 */
public class StoneMiningBehavior implements Behavior {
    private static final int MINING_PRIORITY = 90; // Medium priority
    private final Random random = new Random();

    @Override
    public boolean shouldExecute(Entity entity) {
        // Any entity with inventory can execute this behavior
        return entity.getInventory() != null;
    }

    @Override
    public List<TaskWithPriority> getTasks(Entity entity) {
        List<TaskWithPriority> tasks = new ArrayList<>();

        if (!(entity instanceof Villager)) {
            return tasks;
        }

        Villager villager = (Villager) entity;

        // Find harvestable stones in the world
        List<Stone> harvestableStones = findHarvestableStones(villager);

        if (!harvestableStones.isEmpty()) {
            // Sort stones by distance or prioritize certain stones based on needs
            Stone bestStone = findBestStone(harvestableStones, villager);

            try {
                // Create mining task
                MineStoneTask miningTask = new MineStoneTask(villager, bestStone);
                tasks.add(new TaskWithPriority(miningTask, MINING_PRIORITY));
            } catch (Exception e) {
                // Skip if there's an issue creating the task
                System.err.println("Error creating MineStoneTask: " + e.getMessage());
            }
        }

        return tasks;
    }

    /**
     * Finds all harvestable stones in the world that are accessible to the villager.
     *
     * @param villager the villager searching for stones
     * @return a list of harvestable stones
     */
    private List<Stone> findHarvestableStones(Villager villager) {
        List<Stone> stones = new ArrayList<>();

        // Get all stones from the game world
        List<Stone> allStones = villager.getHome().getGameWorld().getStones();

        // Maximum distance a villager will consider for mining (in world units)
        final float MAX_MINING_DISTANCE = 250.0f;

        // Villager position
        float villagerX = villager.getX();
        float villagerY = villager.getY();

        // Filter for harvestable stones within reasonable distance
        for (Stone stone : allStones) {
            // Check if stone is harvestable
            if (stone.isHarvestable()) {
                // Calculate distance to stone
                float stoneX = stone.getX() + stone.getWidth() / 2; // Stone center X
                float stoneY = stone.getY() + stone.getHeight() / 2; // Stone center Y

                float dx = stoneX - villagerX;
                float dy = stoneY - villagerY;
                float distance = (float) Math.sqrt(dx * dx + dy * dy);

                // If stone is within range, add it to the list
                if (distance <= MAX_MINING_DISTANCE) {
                    stones.add(stone);
                }
            }
        }

        // Sort stones by distance (closest first)
        stones.sort((s1, s2) -> {
            float s1CenterX = s1.getX() + s1.getWidth() / 2;
            float s1CenterY = s1.getY() + s1.getHeight() / 2;
            float s2CenterX = s2.getX() + s2.getWidth() / 2;
            float s2CenterY = s2.getY() + s2.getHeight() / 2;

            float dist1 = (float) Math.hypot(s1CenterX - villagerX, s1CenterY - villagerY);
            float dist2 = (float) Math.hypot(s2CenterX - villagerX, s2CenterY - villagerY);

            return Float.compare(dist1, dist2);
        });

        // Limit the number of stones to consider to avoid overwhelming the villager
        int maxStonesToConsider = 3;
        if (stones.size() > maxStonesToConsider) {
            stones = stones.subList(0, maxStonesToConsider);
        }

        return stones;
    }

    /**
     * Finds the best stone to mine based on distance, yield, and other factors.
     *
     * @param stones the list of harvestable stones
     * @param villager the villager who will mine
     * @return the best stone to mine
     */
    private Stone findBestStone(List<Stone> stones, Villager villager) {
        if (stones.isEmpty()) {
            return null;
        }

        // For stones, we might want to prioritize:
        // 1. Larger stones (more yield)
        // 2. Stones that are about to be depleted

        // Prioritize larger stones
        Stone bestStone = stones.get(0); // Default to closest

        for (Stone stone : stones) {
            // If it's significantly closer, prefer it regardless of size
            float bestDist = distanceTo(bestStone, villager);
            float currentDist = distanceTo(stone, villager);

            if (currentDist < bestDist * 0.7f) { // Within 70% of the distance
                bestStone = stone;
                continue;
            }

            // Otherwise, prefer larger stones
            if (getSizeRank(stone) > getSizeRank(bestStone)) {
                // Make sure it's not too much farther away
                if (currentDist < bestDist * 1.5f) { // No more than 50% farther
                    bestStone = stone;
                }
            }
        }

        return bestStone;
    }

    /**
     * Calculates the distance from a villager to a stone.
     *
     * @param stone the stone
     * @param villager the villager
     * @return the distance
     */
    private float distanceTo(Stone stone, Villager villager) {
        float stoneCenterX = stone.getX() + stone.getWidth() / 2;
        float stoneCenterY = stone.getY() + stone.getHeight() / 2;
        float villagerX = villager.getX();
        float villagerY = villager.getY();

        return (float) Math.hypot(stoneCenterX - villagerX, stoneCenterY - villagerY);
    }

    /**
     * Gets a numeric rank for stone size (larger = higher).
     *
     * @param stone the stone
     * @return the size rank
     */
    private int getSizeRank(Stone stone) {
        switch (stone.getSizeEnum()) {
            case BOULDER: return 4;
            case LARGE: return 3;
            case MEDIUM: return 2;
            case SMALL: return 1;
            default: return 0;
        }
    }

    @Override
    public String getName() {
        return "Stone Mining";
    }
}