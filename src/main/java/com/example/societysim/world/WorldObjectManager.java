package com.example.societysim.world;

import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.ITickable;
import com.example.societysim.engine.SimulationEngine;
import com.example.societysim.objects.Stone;
import com.example.societysim.objects.Tree;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Manages world objects like trees, stones, and other environmental features.
 * Handles spawning, updating, and removing these objects with improved placement logic.
 * Uses generic collections to handle any type of world object that extends Building.
 * REFACTORED: Now uses generic approach instead of hardcoded object types.
 */
public class WorldObjectManager implements ITickable {
    // Generic collections for objects
    private final Map<Class<? extends Building>, List<Building>> objects = new HashMap<>();
    private final Map<Class<? extends Building>, List<Building>> pendingAdditions = new HashMap<>();
    private final Map<Class<? extends Building>, List<Building>> pendingRemovals = new HashMap<>();
    private boolean isUpdating = false;

    private final Random random = new Random();
    private final GameWorld gameWorld;

    // Tree generation settings
    private static final int INITIAL_TREES = 20;
    private static final int MAX_TREES = 100;
    private static final int NEW_TREE_INTERVAL = 12000; // Ticks between natural tree generation
    private int treeGenerationCounter = 0;

    // MODIFIED: Added constants for fruit-bearing tree generation
    private static final float FRUIT_TREE_CHANCE_IN_CLUSTER = 0.15f; // 15% chance in clusters
    private static final float FRUIT_TREE_CHANCE_INDIVIDUAL = 0.05f; // Only 5% chance for individual trees

    // Tree clustering settings
    private static final int CLUSTER_MIN_SIZE = 3;
    private static final int CLUSTER_MAX_SIZE = 8;
    private static final float CLUSTER_RADIUS_BASE = 50.0f;
    private static final float CLUSTER_RADIUS_VARIANCE = 30.0f;

    // Stone generation settings - only used for initial generation
    private static final int INITIAL_STONES = 15;
    private static final int MAX_STONES = 50;

    // Object placement settings
    private static final float MIN_DISTANCE_BETWEEN_OBJECTS = 20.0f;
    private static final float MIN_DISTANCE_FROM_BUILDINGS = 15.0f;
    private static final int MAX_PLACEMENT_ATTEMPTS = 50;

    /**
     * Creates a new world object manager for the specified game world.
     *
     * @param gameWorld the game world
     */
    public WorldObjectManager(GameWorld gameWorld) {
        this.gameWorld = gameWorld;
        
        // Initialize collections for known object types
        initializeCollections(Tree.class);
        initializeCollections(Stone.class);
    }
    
    /**
     * Initializes collections for a specific object type.
     *
     * @param objectType the class of the object type
     */
    private void initializeCollections(Class<? extends Building> objectType) {
        objects.put(objectType, new ArrayList<>());
        pendingAdditions.put(objectType, new ArrayList<>());
        pendingRemovals.put(objectType, new ArrayList<>());
    }

    /**
     * Initializes the world with objects.
     * Should be called after setting the simulation engine.
     *
     * @param engine the simulation engine
     */
    public void initialize(SimulationEngine engine) {
        // Generate initial natural resources
        generateInitialTreeClusters();
        generateInitialStones();

        // Register with engine
        if (engine != null) {
            engine.registerSystem(this);
        }
    }

    /**
     * Generates initial tree clusters in the world.
     * Creates natural-looking groups of trees rather than randomly distributed individuals.
     * MODIFIED: Now controls fruit-bearing trees as a rare feature.
     */
    private void generateInitialTreeClusters() {
        // Get world bounds from villages
        float[] bounds = getWorldBounds();
        float worldMinX = bounds[0];
        float worldMinY = bounds[1];
        float worldMaxX = bounds[2];
        float worldMaxY = bounds[3];

        // Calculate available area
        float worldWidth = worldMaxX - worldMinX;
        float worldHeight = worldMaxY - worldMinY;

        // Determine number of clusters based on world size
        int numClusters = Math.max(3, Math.min(10, (int)(worldWidth * worldHeight / 250000)));

        // Generate tree clusters
        for (int c = 0; c < numClusters; c++) {
            // Pick cluster center (with margin from edges)
            float margin = 100.0f;
            float centerX = worldMinX + margin + random.nextFloat() * (worldWidth - 2 * margin);
            float centerY = worldMinY + margin + random.nextFloat() * (worldHeight - 2 * margin);

            // Ensure cluster center doesn't overlap with buildings
            if (!isValidLocation(centerX, centerY, 0, 0)) {
                continue; // Skip this cluster if we can't place its center
            }

            // Determine cluster size
            int clusterSize = CLUSTER_MIN_SIZE + random.nextInt(CLUSTER_MAX_SIZE - CLUSTER_MIN_SIZE + 1);

            // Determine cluster radius (smaller clusters are more dense)
            float clusterRadius = CLUSTER_RADIUS_BASE + random.nextFloat() * CLUSTER_RADIUS_VARIANCE;

            // Generate trees in this cluster
            for (int i = 0; i < clusterSize; i++) {
                // Trees are more likely to be near the center than the edges
                float distanceFactor = (float)Math.pow(random.nextFloat(), 1.5); // Power curve for more central density
                float distance = distanceFactor * clusterRadius;
                float angle = random.nextFloat() * (float)Math.PI * 2; // Random direction

                float treeX = centerX + distance * (float)Math.cos(angle);
                float treeY = centerY + distance * (float)Math.sin(angle);

                // Create tree with random growth stage (weighted toward maturity in clusters)
                Tree.GrowthStage stage = selectTreeStage(true);

                // MODIFIED: Determine if this tree can bear fruit (rare)
                boolean canBearFruit = random.nextFloat() < FRUIT_TREE_CHANCE_IN_CLUSTER;

                // Check if position is valid (not overlapping with other objects or buildings)
                if (isValidTreeLocation(treeX, treeY, stage)) {
                    // MODIFIED: Create tree with explicit fruit-bearing status
                    Tree tree = new Tree(treeX, treeY, stage, canBearFruit);
                    addObject(tree);

                    // Log fruit-bearing trees for debugging
                    if (canBearFruit) {
                        System.out.println("Created a fruit-bearing tree in cluster at " + treeX + ", " + treeY);
                    }
                }
            }
        }

        // Add some individual trees outside of clusters
        int remainingTrees = Math.max(0, INITIAL_TREES - getTreeCount());
        for (int i = 0; i < remainingTrees; i++) {
            placeIndividualTree();
        }
    }

    /**
     * Selects a tree growth stage based on whether it's in a cluster.
     *
     * @param inCluster true if the tree is part of a cluster
     * @return the selected growth stage
     */
    private Tree.GrowthStage selectTreeStage(boolean inCluster) {
        float stageRoll = random.nextFloat();

        if (inCluster) {
            // Clusters have more mature trees (established forest areas)
            if (stageRoll < 0.05f) {
                return Tree.GrowthStage.SAPLING;
            } else if (stageRoll < 0.25f) {
                return Tree.GrowthStage.YOUNG;
            } else if (stageRoll < 0.85f) {
                return Tree.GrowthStage.MATURE;
            } else {
                return Tree.GrowthStage.OLD;
            }
        } else {
            // Individual trees are more likely to be young or saplings
            if (stageRoll < 0.25f) {
                return Tree.GrowthStage.SAPLING;
            } else if (stageRoll < 0.65f) {
                return Tree.GrowthStage.YOUNG;
            } else if (stageRoll < 0.9f) {
                return Tree.GrowthStage.MATURE;
            } else {
                return Tree.GrowthStage.OLD;
            }
        }
    }

    /**
     * Places an individual tree in a valid location.
     * MODIFIED: Now controls fruit-bearing trees as a rare feature.
     *
     * @return true if placement was successful
     */
    private boolean placeIndividualTree() {
        float[] bounds = getWorldBounds();

        // MODIFIED: Determine if this individual tree can bear fruit (very rare)
        boolean canBearFruit = random.nextFloat() < FRUIT_TREE_CHANCE_INDIVIDUAL;

        // Try multiple times to find a valid position
        for (int attempt = 0; attempt < MAX_PLACEMENT_ATTEMPTS; attempt++) {
            float x = bounds[0] + random.nextFloat() * (bounds[2] - bounds[0]);
            float y = bounds[1] + random.nextFloat() * (bounds[3] - bounds[1]);

            Tree.GrowthStage stage = selectTreeStage(false);

            if (isValidTreeLocation(x, y, stage)) {
                // MODIFIED: Create tree with explicit fruit-bearing status
                Tree tree = new Tree(x, y, stage, canBearFruit);
                addObject(tree);

                // Log fruit-bearing trees for debugging
                if (canBearFruit) {
                    System.out.println("Created a fruit-bearing individual tree at " + x + ", " + y);
                }

                return true;
            }
        }

        return false; // Failed to place after maximum attempts
    }

    /**
     * Generates initial stones in the world with improved placement.
     * These are the only stones that will exist in the game - no respawning.
     */
    private void generateInitialStones() {
        // Get world bounds from villages
        float[] bounds = getWorldBounds();

        // Generate stones
        for (int i = 0; i < INITIAL_STONES; i++) {
            placeStone();
        }
    }

    /**
     * Places a stone in a valid location.
     * Only used for initial world generation, not for respawning.
     *
     * @return true if placement was successful
     */
    private boolean placeStone() {
        float[] bounds = getWorldBounds();

        // Try multiple times to find a valid position
        for (int attempt = 0; attempt < MAX_PLACEMENT_ATTEMPTS; attempt++) {
            float x = bounds[0] + random.nextFloat() * (bounds[2] - bounds[0]);
            float y = bounds[1] + random.nextFloat() * (bounds[3] - bounds[1]);

            // Create stone with random size
            Stone.Size size = getRandomStoneSize();

            if (isValidStoneLocation(x, y, size)) {
                Stone stone = new Stone(x, y, size);
                addObject(stone);
                return true;
            }
        }

        return false; // Failed to place after maximum attempts
    }

    /**
     * Generates a random stone size with weighted distribution.
     *
     * @return the stone size
     */
    private Stone.Size getRandomStoneSize() {
        float roll = random.nextFloat();

        if (roll < 0.4f) {
            return Stone.Size.SMALL;
        } else if (roll < 0.7f) {
            return Stone.Size.MEDIUM;
        } else if (roll < 0.9f) {
            return Stone.Size.LARGE;
        } else {
            return Stone.Size.BOULDER;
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

        for (Village village : gameWorld.getVillages()) {
            worldMinX = Math.min(worldMinX, village.getX() - 500);
            worldMinY = Math.min(worldMinY, village.getY() - 500);
            worldMaxX = Math.max(worldMaxX, village.getX() + village.getWidth() + 500);
            worldMaxY = Math.max(worldMaxY, village.getY() + village.getHeight() + 500);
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
     * Generic method to add any world object.
     *
     * @param object the object to add
     * @param <T> the type of the object
     */
    @SuppressWarnings("unchecked")
    public <T extends Building> void addObject(T object) {
        Class<T> objectType = (Class<T>) object.getClass();
        
        // Ensure collections exist for this type
        if (!objects.containsKey(objectType)) {
            initializeCollections(objectType);
        }
        
        if (isUpdating) {
            pendingAdditions.get(objectType).add(object);
        } else {
            objects.get(objectType).add(object);

            // Register object with simulation engine if it's tickable
            if (object instanceof ITickable && gameWorld.getSimulationEngine() != null) {
                gameWorld.getSimulationEngine().registerSystem((ITickable) object);
            }
        }
    }
    
    /**
     * Adds a tree to the world (backward compatibility).
     *
     * @param tree the tree to add
     */
    public void addTree(Tree tree) {
        addObject(tree);
    }

    /**
     * Adds a stone to the world (backward compatibility).
     *
     * @param stone the stone to add
     */
    public void addStone(Stone stone) {
        addObject(stone);
    }

    /**
     * Generic method to remove any world object.
     *
     * @param object the object to remove
     * @param <T> the type of the object
     * @return true if the object was or will be removed
     */
    @SuppressWarnings("unchecked")
    public <T extends Building> boolean removeObject(T object) {
        Class<T> objectType = (Class<T>) object.getClass();
        
        if (!objects.containsKey(objectType)) {
            return false;
        }
        
        if (isUpdating) {
            pendingRemovals.get(objectType).add(object);
            return objects.get(objectType).contains(object);
        } else {
            // Unregister object from simulation engine if it's tickable
            if (object instanceof ITickable && gameWorld.getSimulationEngine() != null) {
                gameWorld.getSimulationEngine().unregisterSystem((ITickable) object);
            }
            
            return objects.get(objectType).remove(object);
        }
    }
    
    /**
     * Removes a tree from the world (backward compatibility).
     *
     * @param tree the tree to remove
     * @return true if the tree was or will be removed
     */
    public boolean removeTree(Tree tree) {
        return removeObject(tree);
    }

    /**
     * Removes a stone from the world (backward compatibility).
     *
     * @param stone the stone to remove
     * @return true if the stone was or will be removed
     */
    public boolean removeStone(Stone stone) {
        return removeObject(stone);
    }

    /**
     * Generic method to get all objects of a specific type.
     *
     * @param objectType the class of the object type
     * @param <T> the type of the objects
     * @return a list of all objects of the specified type
     */
    @SuppressWarnings("unchecked")
    public <T extends Building> List<T> getObjects(Class<T> objectType) {
        List<Building> objectList = objects.get(objectType);
        if (objectList == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>((List<T>) objectList);
    }
    
    /**
     * Gets all trees in the world (backward compatibility).
     *
     * @return a list of all trees
     */
    public List<Tree> getTrees() {
        return getObjects(Tree.class);
    }

    /**
     * MODIFIED: Gets all fruit-bearing trees in the world.
     *
     * @return a list of all fruit-bearing trees
     */
    public List<Tree> getFruitBearingTrees() {
        List<Tree> fruitTrees = new ArrayList<>();
        for (Tree tree : getObjects(Tree.class)) {
            if (tree.isFruitBearing()) {
                fruitTrees.add(tree);
            }
        }
        return fruitTrees;
    }

    /**
     * Gets all stones in the world (backward compatibility).
     *
     * @return a list of all stones
     */
    public List<Stone> getStones() {
        return getObjects(Stone.class);
    }

    /**
     * Generic method to find an object at the specified position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param objectType the class of the object type to search for
     * @param <T> the type of the object
     * @return the object at the position, or null if none
     */
    public <T extends Building> T findObjectAt(float x, float y, Class<T> objectType) {
        List<T> objectList = getObjects(objectType);
        for (T object : objectList) {
            if (object.isInside(x, y)) {
                return object;
            }
        }
        return null;
    }
    
    /**
     * Finds a tree at the specified position (backward compatibility).
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the tree at the position, or null if none
     */
    public Tree findTreeAt(float x, float y) {
        return findObjectAt(x, y, Tree.class);
    }

    /**
     * Finds a stone at the specified position (backward compatibility).
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the stone at the position, or null if none
     */
    public Stone findStoneAt(float x, float y) {
        return findObjectAt(x, y, Stone.class);
    }

    @Override
    public void tick() {
        isUpdating = true;

        try {
            // Process natural tree growth and generation
            treeGenerationCounter++;

            // Only try to generate a tree if counter threshold is met AND a probability check passes
            if (getTreeCount() < MAX_TREES && treeGenerationCounter >= NEW_TREE_INTERVAL) {
                treeGenerationCounter = 0;

                // Added probability check - only 25% chance to attempt tree generation
                // This further slows down the tree respawn rate
                if (random.nextFloat() < 0.25f) {
                    generateNewTree();
                }
            }

            // MODIFIED: Removed stone generation logic entirely
            // Stones no longer respawn in the game world

            // Check for dead trees
            List<Tree> treesCopy = getObjects(Tree.class);
            for (Tree tree : treesCopy) {
                if (tree.getHealth() <= 0) {
                    removeObject(tree);
                    System.out.println("Tree died and will be removed");
                }
            }

            // Check for depleted stones - these will be removed but not replaced
            List<Stone> stonesCopy = getObjects(Stone.class);
            for (Stone stone : stonesCopy) {
                if (!stone.isHarvestable() && stone.getHealth() <= 0) {
                    removeObject(stone);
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
        // Process all object types
        for (Class<? extends Building> objectType : objects.keySet()) {
            // Process removals
            List<Building> removals = pendingRemovals.get(objectType);
            for (Building object : removals) {
                objects.get(objectType).remove(object);
                if (object instanceof ITickable && gameWorld.getSimulationEngine() != null) {
                    gameWorld.getSimulationEngine().unregisterSystem((ITickable) object);
                }
            }
            
            // Process additions
            List<Building> additions = pendingAdditions.get(objectType);
            for (Building object : additions) {
                objects.get(objectType).add(object);
                if (object instanceof ITickable && gameWorld.getSimulationEngine() != null) {
                    gameWorld.getSimulationEngine().registerSystem((ITickable) object);
                }
            }
            
            // Clear pending lists
            removals.clear();
            additions.clear();
        }
    }

    /**
     * Generates a new tree in the world naturally.
     * Implements improved placement logic for natural tree spread.
     * MODIFIED: Now controls fruit-bearing trees as a rare feature.
     */
    private void generateNewTree() {
        // Increased threshold for spawning near existing trees
        // Now 90% chance (up from 80%) to prefer natural spread from existing trees
        if (random.nextFloat() < 0.9f && getTreeCount() > 0) {
            // Get a list of mature trees (which can produce seeds)
            List<Tree> matureTrees = new ArrayList<>();
            for (Tree tree : getObjects(Tree.class)) {
                if (tree.getGrowthStage() == Tree.GrowthStage.MATURE) {
                    matureTrees.add(tree);
                }
            }

            // If there are mature trees, spawn near one
            if (!matureTrees.isEmpty()) {
                Tree parentTree = matureTrees.get(random.nextInt(matureTrees.size()));

                // MODIFIED: Children of fruit trees are more likely to be fruit trees (genetic inheritance)
                boolean parentIsFruitTree = parentTree.isFruitBearing();
                float fruitTreeChance = parentIsFruitTree ? 0.3f : FRUIT_TREE_CHANCE_IN_CLUSTER;
                boolean canBearFruit = random.nextFloat() < fruitTreeChance;

                // Reduced number of placement attempts to make successful placement less likely
                // Try only a few locations around parent tree
                for (int attempt = 0; attempt < 5; attempt++) { // Reduced from MAX_PLACEMENT_ATTEMPTS to 5
                    // Trees tend to spread in a certain direction (simulated wind direction)
                    float angleBase = random.nextFloat() * (float)Math.PI * 2;
                    float angleVariance = (float)Math.PI / 4; // 45 degree variance
                    float angle = angleBase + (random.nextFloat() * 2 - 1) * angleVariance;

                    // Distance based on seed spread probability (most seeds fall close to parent)
                    float distanceFactor = (float)Math.pow(random.nextFloat(), 0.5); // Square root makes closer more likely
                    float spreadDistance = 20.0f + distanceFactor * 80.0f;

                    float x = parentTree.getX() + (float)Math.cos(angle) * spreadDistance;
                    float y = parentTree.getY() + (float)Math.sin(angle) * spreadDistance;

                    // New trees are always saplings
                    if (isValidTreeLocation(x, y, Tree.GrowthStage.SAPLING)) {
                        // MODIFIED: Create tree with explicit fruit-bearing status
                        Tree newTree = new Tree(x, y, Tree.GrowthStage.SAPLING, canBearFruit);
                        addObject(newTree);

                        // Log fruit-bearing tree creation
                        if (canBearFruit) {
                            System.out.println("A new fruit-bearing sapling has sprouted" +
                                    (parentIsFruitTree ? " from a fruit-bearing parent" : "") +
                                    " at " + x + ", " + y);
                        } else {
                            System.out.println("A new tree sapling has sprouted near a mature tree at " + x + ", " + y);
                        }

                        return;
                    }
                }
            }
        }

        // Reduced chance of random tree placement
        // If we can't spawn near a tree, try a random location with only 10% chance
        if (random.nextFloat() < 0.1f) {
            // MODIFIED: Very low chance for random fruit tree (wilderness apple tree)
            boolean canBearFruit = random.nextFloat() < FRUIT_TREE_CHANCE_INDIVIDUAL;

            // Try to place an individual tree
            if (placeIndividualTree()) {
                System.out.println("A new tree sapling has sprouted in a random location");
            }
        }
    }

    /**
     * Checks if a location is valid for object placement.
     * Checks for overlaps with existing objects and buildings.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the object width
     * @param height the object height
     * @return true if the location is valid
     */
    private boolean isValidLocation(float x, float y, float width, float height) {
        // Check if location overlaps with any building
        for (Building building : gameWorld.getAllBuildings()) {
            if (checkOverlap(x, y, width, height,
                    building.getX(), building.getY(),
                    building.getWidth(), building.getHeight(),
                    MIN_DISTANCE_FROM_BUILDINGS)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Checks if a location is valid for tree placement.
     * Checks for overlaps with existing trees, stones, and buildings.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param stage the tree growth stage
     * @return true if the location is valid
     */
    private boolean isValidTreeLocation(float x, float y, Tree.GrowthStage stage) {
        float width = Tree.getWidthForStage(stage);
        float height = Tree.getHeightForStage(stage);

        // Basic location validity check (buildings)
        if (!isValidLocation(x, y, width, height)) {
            return false;
        }

        // Check if location overlaps with any existing tree
        for (Tree tree : getObjects(Tree.class)) {
            if (checkOverlap(x, y, width, height,
                    tree.getX(), tree.getY(),
                    tree.getWidth(), tree.getHeight(),
                    MIN_DISTANCE_BETWEEN_OBJECTS)) {
                return false;
            }
        }

        // Check if location overlaps with any stone
        for (Stone stone : getObjects(Stone.class)) {
            if (checkOverlap(x, y, width, height,
                    stone.getX(), stone.getY(),
                    stone.getWidth(), stone.getHeight(),
                    MIN_DISTANCE_BETWEEN_OBJECTS)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Checks if a location is valid for stone placement.
     * Checks for overlaps with existing trees, stones, and buildings.
     * Used only for initial world generation.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param size the stone size
     * @return true if the location is valid
     */
    private boolean isValidStoneLocation(float x, float y, Stone.Size size) {
        float width = Stone.getWidthForSize(size);
        float height = Stone.getHeightForSize(size);

        // Basic location validity check (buildings)
        if (!isValidLocation(x, y, width, height)) {
            return false;
        }

        // Check if location overlaps with any existing tree
        for (Tree tree : getObjects(Tree.class)) {
            if (checkOverlap(x, y, width, height,
                    tree.getX(), tree.getY(),
                    tree.getWidth(), tree.getHeight(),
                    MIN_DISTANCE_BETWEEN_OBJECTS)) {
                return false;
            }
        }

        // Check if location overlaps with any stone
        for (Stone stone : getObjects(Stone.class)) {
            if (checkOverlap(x, y, width, height,
                    stone.getX(), stone.getY(),
                    stone.getWidth(), stone.getHeight(),
                    MIN_DISTANCE_BETWEEN_OBJECTS)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Checks if two rectangles overlap, considering a minimum separation distance.
     *
     * @param x1 first rectangle x
     * @param y1 first rectangle y
     * @param w1 first rectangle width
     * @param h1 first rectangle height
     * @param x2 second rectangle x
     * @param y2 second rectangle y
     * @param w2 second rectangle width
     * @param h2 second rectangle height
     * @param minDistance minimum distance between rectangles
     * @return true if the rectangles overlap considering the minimum distance
     */
    private boolean checkOverlap(float x1, float y1, float w1, float h1,
                                 float x2, float y2, float w2, float h2,
                                 float minDistance) {
        // Expand the second rectangle by the minimum distance in all directions
        x2 -= minDistance;
        y2 -= minDistance;
        w2 += 2 * minDistance;
        h2 += 2 * minDistance;

        // Check for overlap using standard rectangle intersection
        return !(x1 + w1 <= x2 || x2 + w2 <= x1 || y1 + h1 <= y2 || y2 + h2 <= y1);
    }

    /**
     * Generic method to get the count of objects of a specific type.
     *
     * @param objectType the class of the object type
     * @return the number of objects of the specified type
     */
    public int getObjectCount(Class<? extends Building> objectType) {
        List<Building> objectList = objects.get(objectType);
        return objectList != null ? objectList.size() : 0;
    }
    
    /**
     * Gets the count of trees in the world (backward compatibility).
     *
     * @return the number of trees
     */
    public int getTreeCount() {
        return getObjectCount(Tree.class);
    }

    /**
     * MODIFIED: Gets the count of fruit-bearing trees in the world.
     *
     * @return the number of fruit-bearing trees
     */
    public int getFruitTreeCount() {
        int count = 0;
        for (Tree tree : getObjects(Tree.class)) {
            if (tree.isFruitBearing()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Gets the count of stones in the world (backward compatibility).
     *
     * @return the number of stones
     */
    public int getStoneCount() {
        return getObjectCount(Stone.class);
    }

    /**
     * Gets statistics about the natural resources in the world.
     *
     * @return a string containing resource statistics
     */
    public String getResourceStatistics() {
        StringBuilder stats = new StringBuilder();
        stats.append("World Resources:\n");
        stats.append("  Trees: ").append(getTreeCount()).append("/").append(MAX_TREES).append("\n");

        // MODIFIED: Add fruit tree statistics
        stats.append("  Fruit Trees: ").append(getFruitTreeCount()).append(" (")
                .append(String.format("%.1f%%", (float)getFruitTreeCount() / Math.max(1, getTreeCount()) * 100))
                .append(")\n");

        stats.append("  Stones: ").append(getStoneCount()).append("/").append(MAX_STONES);
        stats.append(" (non-renewable)");
        return stats.toString();
    }
}