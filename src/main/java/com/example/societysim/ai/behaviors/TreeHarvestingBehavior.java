package com.example.societysim.ai.behaviors;

import com.example.societysim.ai.Behavior;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.objects.Tree;
import com.example.societysim.tasks.HarvestTreeTask;
import com.example.societysim.tasks.TaskWithPriority;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A behavior that makes villagers harvest trees when they are ready.
 * This is a medium-priority behavior.
 */
public class TreeHarvestingBehavior implements Behavior {
    private static final int HARVEST_PRIORITY = 65; // Medium-high priority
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

        // Find harvestable trees in the world
        List<Tree> harvestableTrees = findHarvestableTrees(villager);

        if (!harvestableTrees.isEmpty()) {
            // Sort trees by distance or prioritize certain trees based on needs
            Tree bestTree = findBestTree(harvestableTrees, villager);

            try {
                // Create harvest task
                HarvestTreeTask harvestTask = new HarvestTreeTask(villager, bestTree);
                tasks.add(new TaskWithPriority(harvestTask, HARVEST_PRIORITY));
            } catch (Exception e) {
                // Skip if there's an issue creating the task
                System.err.println("Error creating HarvestTreeTask: " + e.getMessage());
            }
        }

        return tasks;
    }

    /**
     * Finds all harvestable trees in the world that are accessible to the villager.
     *
     * @param villager the villager searching for trees
     * @return a list of harvestable trees
     */
    private List<Tree> findHarvestableTrees(Villager villager) {
        List<Tree> trees = new ArrayList<>();

        // Get all trees from the game world
        List<Tree> allTrees = villager.getHome().getGameWorld().getTrees();

        // Maximum distance a villager will consider for harvesting (in world units)
        final float MAX_HARVEST_DISTANCE = 300.0f;

        // Villager position
        float villagerX = villager.getX();
        float villagerY = villager.getY();

        // Filter for harvestable trees within reasonable distance
        for (Tree tree : allTrees) {
            // Check if tree is harvestable
            if (tree.isHarvestable()) {
                // Calculate distance to tree
                float treeX = tree.getX() + tree.getWidth() / 2; // Tree center X
                float treeY = tree.getY() + tree.getHeight() / 2; // Tree center Y

                float dx = treeX - villagerX;
                float dy = treeY - villagerY;
                float distance = (float) Math.sqrt(dx * dx + dy * dy);

                // If tree is within range, add it to the list
                if (distance <= MAX_HARVEST_DISTANCE) {
                    trees.add(tree);
                }
            }
        }

        // Sort trees by distance (closest first)
        trees.sort((t1, t2) -> {
            float t1CenterX = t1.getX() + t1.getWidth() / 2;
            float t1CenterY = t1.getY() + t1.getHeight() / 2;
            float t2CenterX = t2.getX() + t2.getWidth() / 2;
            float t2CenterY = t2.getY() + t2.getHeight() / 2;

            float dist1 = (float) Math.hypot(t1CenterX - villagerX, t1CenterY - villagerY);
            float dist2 = (float) Math.hypot(t2CenterX - villagerX, t2CenterY - villagerY);

            return Float.compare(dist1, dist2);
        });

        // Limit the number of trees to consider to avoid overwhelming the villager
        int maxTreesToConsider = 5;
        if (trees.size() > maxTreesToConsider) {
            trees = trees.subList(0, maxTreesToConsider);
        }

        return trees;
    }

    /**
     * Finds the best tree to harvest based on distance, yield, and other factors.
     *
     * @param trees the list of harvestable trees
     * @param villager the villager who will harvest
     * @return the best tree to harvest
     */
    private Tree findBestTree(List<Tree> trees, Villager villager) {
        if (trees.isEmpty()) {
            return null;
        }

        // Trees are already sorted by distance, but we might want to prioritize:
        // 1. Mature trees with fruit over those without
        // 2. Trees that are almost dead (to get final resources)
        // 3. Trees with the most potential yield

        // For now, prioritize trees with fruits
        for (Tree tree : trees) {
            if (tree.getFruitCount() > 0) {
                return tree;
            }
        }

        // If no tree has fruits, just take the closest one
        return trees.get(0);
    }

    @Override
    public String getName() {
        return "Tree Harvesting";
    }
}