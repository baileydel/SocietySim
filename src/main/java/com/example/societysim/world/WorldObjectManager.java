package com.example.societysim.world;

import com.example.societysim.engine.ITickable;
import com.example.societysim.engine.SimulationEngine;
import com.example.societysim.objects.Stone;
import com.example.societysim.objects.Tree;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Manages world objects like trees, stones, and other environmental features.
 * Handles spawning, updating, and removing these objects.
 * Updated with safe collection handling to prevent concurrent modification exceptions.
 */
public class WorldObjectManager implements ITickable {
    // Collections for objects
    private final List<Tree> trees = new ArrayList<>();
    private final List<Stone> stones = new ArrayList<>();

    // Pending collections for safe modification
    private final List<Tree> pendingTreeAdditions = new ArrayList<>();
    private final List<Tree> pendingTreeRemovals = new ArrayList<>();
    private final List<Stone> pendingStoneAdditions = new ArrayList<>();
    private final List<Stone> pendingStoneRemovals = new ArrayList<>();
    private boolean isUpdating = false;

    private final Random random = new Random();
    private final GameWorld gameWorld;

    // Tree generation settings
    private static final int INITIAL_TREES = 20;
    private static final int MAX_TREES = 100;
    private static final int NEW_TREE_INTERVAL = 2000; // Ticks between natural tree generation
    private int treeGenerationCounter = 0;

    // Stone generation settings
    private static final int INITIAL_STONES = 15;
    private static final int MAX_STONES = 50;
    private static final int NEW_STONE_INTERVAL = 3000; // Ticks between natural stone generation
    private int stoneGenerationCounter = 0;

    /**
     * Creates a new world object manager for the specified game world.
     *
     * @param gameWorld the game world
     */
    public WorldObjectManager(GameWorld gameWorld) {
        this.gameWorld = gameWorld;
    }

    /**
     * Initializes the world with objects.
     * Should be called after setting the simulation engine.
     *
     * @param engine the simulation engine
     */
    public void initialize(SimulationEngine engine) {
        // Generate initial natural resources
        generateInitialTrees();
        generateInitialStones();

        // Register with engine
        if (engine != null) {
            engine.registerSystem(this);
        }
    }

    /**
     * Generates initial trees in the world.
     */
    private void generateInitialTrees() {
        // Get world bounds from villages
        float[] bounds = getWorldBounds();
        float worldMinX = bounds[0];
        float worldMinY = bounds[1];
        float worldMaxX = bounds[2];
        float worldMaxY = bounds[3];

        // Generate trees
        for (int i = 0; i < INITIAL_TREES; i++) {
            float x = worldMinX + random.nextFloat() * (worldMaxX - worldMinX);
            float y = worldMinY + random.nextFloat() * (worldMaxY - worldMinY);

            // Create tree with random growth stage
            Tree.GrowthStage stage;
            float stageRoll = random.nextFloat();
            if (stageRoll < 0.1f) {
                stage = Tree.GrowthStage.SAPLING;
            } else if (stageRoll < 0.4f) {
                stage = Tree.GrowthStage.YOUNG;
            } else if (stageRoll < 0.8f) {
                stage = Tree.GrowthStage.MATURE;
            } else {
                stage = Tree.GrowthStage.OLD;
            }

            Tree tree = new Tree(x, y, stage);
            addTree(tree);
        }
    }

    /**
     * Generates initial stones in the world.
     */
    private void generateInitialStones() {
        // Get world bounds from villages
        float[] bounds = getWorldBounds();
        float worldMinX = bounds[0];
        float worldMinY = bounds[1];
        float worldMaxX = bounds[2];
        float worldMaxY = bounds[3];

        // Generate stones
        for (int i = 0; i < INITIAL_STONES; i++) {
            float x = worldMinX + random.nextFloat() * (worldMaxX - worldMinX);
            float y = worldMinY + random.nextFloat() * (worldMaxY - worldMinY);

            // Create stone with random size
            Stone stone = new Stone(x, y); // Constructor chooses random size
            addStone(stone);
        }
    }

    /**
     * Gets the world bounds based on village positions.
     *
     * @return array of [minX, minY, maxX, maxY]
     */
    private float[] getWorldBounds() {
        float worldMinX = Float.MAX_VALUE;
        float worldMinY = Float.MAX_VALUE;
        float worldMaxX = Float.MIN_VALUE;
        float worldMaxY = Float.MIN_VALUE;

        for (var village : gameWorld.getVillages()) {
            worldMinX = Math.min(worldMinX, village.getX() - 500);
            worldMinY = Math.min(worldMinY, village.getY() - 500);
            worldMaxX = Math.max(worldMaxX, village.getX() + village.getSizeF() + 500);
            worldMaxY = Math.max(worldMaxY, village.getY() + village.getSizeF() + 500);
        }

        // If no villages, use default area
        if (worldMinX == Float.MAX_VALUE) {
            worldMinX = 0;
            worldMinY = 0;
            worldMaxX = 1000;
            worldMaxY = 1000;
        }

        return new float[] { worldMinX, worldMinY, worldMaxX, worldMaxY };
    }

    /**
     * Adds a tree to the world.
     *
     * @param tree the tree to add
     */
    public void addTree(Tree tree) {
        if (isUpdating) {
            pendingTreeAdditions.add(tree);
        } else {
            trees.add(tree);

            // Register tree with simulation engine
            if (gameWorld.getSimulationEngine() != null) {
                gameWorld.getSimulationEngine().registerSystem(tree);
            }
        }
    }

    /**
     * Adds a stone to the world.
     *
     * @param stone the stone to add
     */
    public void addStone(Stone stone) {
        if (isUpdating) {
            pendingStoneAdditions.add(stone);
        } else {
            stones.add(stone);

            // Register stone with simulation engine
            if (gameWorld.getSimulationEngine() != null) {
                gameWorld.getSimulationEngine().registerSystem(stone);
            }
        }
    }

    /**
     * Removes a tree from the world.
     *
     * @param tree the tree to remove
     * @return true if the tree was or will be removed
     */
    public boolean removeTree(Tree tree) {
        if (isUpdating) {
            pendingTreeRemovals.add(tree);
            return trees.contains(tree);
        } else {
            // Unregister tree from simulation engine
            if (gameWorld.getSimulationEngine() != null) {
                gameWorld.getSimulationEngine().unregisterSystem(tree);
            }
            return trees.remove(tree);
        }
    }

    /**
     * Removes a stone from the world.
     *
     * @param stone the stone to remove
     * @return true if the stone was or will be removed
     */
    public boolean removeStone(Stone stone) {
        if (isUpdating) {
            pendingStoneRemovals.add(stone);
            return stones.contains(stone);
        } else {
            // Unregister stone from simulation engine
            if (gameWorld.getSimulationEngine() != null) {
                gameWorld.getSimulationEngine().unregisterSystem(stone);
            }
            return stones.remove(stone);
        }
    }

    /**
     * Gets all trees in the world.
     *
     * @return a list of all trees
     */
    public List<Tree> getTrees() {
        return new ArrayList<>(trees);
    }

    /**
     * Gets all stones in the world.
     *
     * @return a list of all stones
     */
    public List<Stone> getStones() {
        return new ArrayList<>(stones);
    }

    /**
     * Finds a tree at the specified position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the tree at the position, or null if none
     */
    public Tree findTreeAt(float x, float y) {
        // Use a copy to avoid concurrent modification
        for (Tree tree : new ArrayList<>(trees)) {
            if (tree.isInside(x, y)) {
                return tree;
            }
        }
        return null;
    }

    /**
     * Finds a stone at the specified position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the stone at the position, or null if none
     */
    public Stone findStoneAt(float x, float y) {
        // Use a copy to avoid concurrent modification
        for (Stone stone : new ArrayList<>(stones)) {
            if (stone.isInside(x, y)) {
                return stone;
            }
        }
        return null;
    }

    @Override
    public void tick() {
        isUpdating = true;

        try {
            // Process natural tree growth and generation
            treeGenerationCounter++;

            // Occasionally generate new trees naturally if below max
            if (trees.size() < MAX_TREES && treeGenerationCounter >= NEW_TREE_INTERVAL) {
                treeGenerationCounter = 0;
                generateNewTree();
            }

            // Process stone generation
            stoneGenerationCounter++;

            // Occasionally generate new stones naturally if below max
            if (stones.size() < MAX_STONES && stoneGenerationCounter >= NEW_STONE_INTERVAL) {
                stoneGenerationCounter = 0;
                generateNewStone();
            }

            // Check for dead trees
            List<Tree> treesCopy = new ArrayList<>(trees);
            for (Tree tree : treesCopy) {
                if (tree.getHealth() <= 0) {
                    pendingTreeRemovals.add(tree);
                    System.out.println("Tree died and will be removed");
                }
            }

            // Check for depleted stones
            List<Stone> stonesCopy = new ArrayList<>(stones);
            for (Stone stone : stonesCopy) {
                if (!stone.isHarvestable() && stone.getHealth() <= 0) {
                    pendingStoneRemovals.add(stone);
                    System.out.println("Stone depleted and will be removed");
                }
            }
        } finally {
            isUpdating = false;

            // Process all pending operations
            processPendingOperations();
        }
    }

    /**
     * Processes all pending additions and removals.
     * Called at the end of each tick.
     */
    private void processPendingOperations() {
        // Process trees
        for (Tree tree : pendingTreeRemovals) {
            trees.remove(tree);
            if (gameWorld.getSimulationEngine() != null) {
                gameWorld.getSimulationEngine().unregisterSystem(tree);
            }
        }

        for (Tree tree : pendingTreeAdditions) {
            trees.add(tree);
            if (gameWorld.getSimulationEngine() != null) {
                gameWorld.getSimulationEngine().registerSystem(tree);
            }
        }

        // Process stones
        for (Stone stone : pendingStoneRemovals) {
            stones.remove(stone);
            if (gameWorld.getSimulationEngine() != null) {
                gameWorld.getSimulationEngine().unregisterSystem(stone);
            }
        }

        for (Stone stone : pendingStoneAdditions) {
            stones.add(stone);
            if (gameWorld.getSimulationEngine() != null) {
                gameWorld.getSimulationEngine().registerSystem(stone);
            }
        }

        // Clear pending lists
        pendingTreeRemovals.clear();
        pendingTreeAdditions.clear();
        pendingStoneRemovals.clear();
        pendingStoneAdditions.clear();
    }

    /**
     * Generates a new tree in the world naturally.
     * New trees are typically generated as saplings.
     */
    private void generateNewTree() {
        // Find a suitable location - prefer near existing mature trees
        float x, y;

        // 70% chance to spawn near an existing mature tree (seed spreading)
        if (random.nextFloat() < 0.7f && !trees.isEmpty()) {
            // Find mature trees
            List<Tree> matureTrees = new ArrayList<>();
            for (Tree tree : trees) {
                if (tree.getGrowthStage() == Tree.GrowthStage.MATURE) {
                    matureTrees.add(tree);
                }
            }

            // If there are mature trees, spawn near one
            if (!matureTrees.isEmpty()) {
                Tree parentTree = matureTrees.get(random.nextInt(matureTrees.size()));
                float spreadDistance = 50.0f + random.nextFloat() * 100.0f;
                float angle = random.nextFloat() * (float) Math.PI * 2;

                x = parentTree.getX() + (float) Math.cos(angle) * spreadDistance;
                y = parentTree.getY() + (float) Math.sin(angle) * spreadDistance;
            } else {
                // No mature trees, use random location
                x = getRandomWorldX();
                y = getRandomWorldY();
            }
        } else {
            // Random location
            x = getRandomWorldX();
            y = getRandomWorldY();
        }

        // Create new sapling
        Tree newTree = new Tree(x, y, Tree.GrowthStage.SAPLING);
        addTree(newTree);

        System.out.println("A new tree sapling has sprouted at " + x + ", " + y);
    }

    /**
     * Generates a new stone in the world naturally.
     */
    private void generateNewStone() {
        // Stones are not naturally created as frequently as trees
        // They typically appear in hilly or mountainous areas

        // For now, just place at a random location
        float x = getRandomWorldX();
        float y = getRandomWorldY();

        // Create new stone with random size
        Stone newStone = new Stone(x, y);
        addStone(newStone);

        System.out.println("A new stone has formed at " + x + ", " + y);
    }

    /**
     * Gets a random x-coordinate within the world bounds.
     *
     * @return a random x-coordinate
     */
    private float getRandomWorldX() {
        float[] bounds = getWorldBounds();
        return bounds[0] + random.nextFloat() * (bounds[2] - bounds[0]);
    }

    /**
     * Gets a random y-coordinate within the world bounds.
     *
     * @return a random y-coordinate
     */
    private float getRandomWorldY() {
        float[] bounds = getWorldBounds();
        return bounds[1] + random.nextFloat() * (bounds[3] - bounds[1]);
    }

    /**
     * Gets the count of trees in the world.
     *
     * @return the number of trees
     */
    public int getTreeCount() {
        return trees.size();
    }

    /**
     * Gets the count of stones in the world.
     *
     * @return the number of stones
     */
    public int getStoneCount() {
        return stones.size();
    }

    /**
     * Gets statistics about the natural resources in the world.
     *
     * @return a string containing resource statistics
     */
    public String getResourceStatistics() {
        StringBuilder stats = new StringBuilder();
        stats.append("World Resources:\n");
        stats.append("  Trees: ").append(trees.size()).append("/").append(MAX_TREES).append("\n");
        stats.append("  Stones: ").append(stones.size()).append("/").append(MAX_STONES);
        return stats.toString();
    }
}