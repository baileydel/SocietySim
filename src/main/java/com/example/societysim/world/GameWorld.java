package com.example.societysim.world;

import com.example.societysim.engine.CalendarSystem;
import com.example.societysim.items.ItemStack;
import com.example.societysim.items.WheatPlantable;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.House;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.SimulationEngine;
import com.example.societysim.entity.Entity;
import com.example.societysim.entity.Villager;
import com.example.societysim.job.FarmerJob;
import com.example.societysim.objects.Stone;
import com.example.societysim.objects.Tree;
import com.example.societysim.objects.Wall;
import com.example.societysim.pathfinding.PathfindingService;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.world.Area;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Manages the game world state, including villages, buildings, entities, and natural resources.
 * Updated to support trees and stones.
 */
public class GameWorld {
    private final List<Area> areas = new ArrayList<>();
    private final List<Entity> entities = new ArrayList<>();
    private final List<IRenderable> obstacles = new ArrayList<>();

    private SimulationEngine engine;
    private final Random random = new Random();

    private CalendarSystem calendar;

    // Add WorldObjectManager for trees, stones, and other natural resources
    private WorldObjectManager worldObjectManager;
    
    // Pathfinding service for entity navigation
    private PathfindingService pathfindingService;

    /**
     * Creates a new, empty game world.
     */
    public GameWorld() {
    }

    /**
     * Sets the simulation engine for registering systems.
     * Must be called before createInitialWorld().
     *
     * @param engine the simulation engine
     */
    public void setSimulationEngine(SimulationEngine engine) {
        this.engine = engine;
    }

    /**
     * Creates the initial game world with a single village, one building, one farm, and one villager.
     * Now also generates trees and stones.
     */
    public void createInitialWorld() {
        if (engine == null) {
            throw new IllegalStateException("Simulation engine must be set before creating initial world");
        }

        // Create a single village
        createMainVillage(300, 80);

        // Initialize the world object manager
        worldObjectManager = new WorldObjectManager(this);
        worldObjectManager.initialize(engine);
        
        // Initialize pathfinding service
        pathfindingService = new PathfindingService(this);
        System.out.println("Pathfinding service initialized");
    }

    /**
     * Creates the main village with one building, one farm, and one villager.
     */
    private void createMainVillage(float x, float y) {
        // Create a village
        Village village = new Village("Village A", x, y, 200, 10);
        addVillage(village);
        village.setGameWorld(this);
        engine.registerSystem(village);

        // Add a single house building with walls
        float houseOffsetX = 20 + random.nextFloat() * 160;
        float houseOffsetY = 20 + random.nextFloat() * 160;
        House house = new House("Village House", village.getX() + houseOffsetX, village.getY() + houseOffsetY, 30, 30);
        village.addBuilding(house);
        engine.registerSystem(house);
        
        // Set the game world for the house so it can generate walls
        house.setGameWorld(this);

        // Add a single farm
        float farmOffsetX = 20 + random.nextFloat() * 160;
        float farmOffsetY = 20 + random.nextFloat() * 160;
        Farm farm = new Farm(village.getX() + farmOffsetX, village.getY() + farmOffsetY, 40, 40, new WheatPlantable());
        village.addSubArea(farm);
        engine.registerSystem(farm);

        // Add multiple villagers with the Farmer role
        int villagerCount = 5; // Create 5 villagers instead of 1
        for (int i = 0; i < villagerCount; i++) {
            Villager villager = new Villager(village, 8);
            villager.setJob(new FarmerJob(village));

            // Give the villager some wheat seeds to start with
            villager.getInventory().add(new ItemStack(new WheatPlantable().getSeedItem(), 5));

            // Add the villager to the world and register with the engine
            addVillager(villager);
            engine.registerSystem(villager);
        }
    }

    /**
     * Adds an area to the game world.
     *
     * @param area the area to add
     */
    public void addArea(Area area) {
        areas.add(area);
    }

    /**
     * Adds a village to the game world.
     *
     * @param village the village to add
     */
    public void addVillage(Village village) {
        addArea(village);
    }

    /**
     * Adds an entity to the game world.
     *
     * @param entity the entity to add
     */
    public void addEntity(Entity entity) {
        entities.add(entity);
    }

    /**
     * Adds a villager to the game world.
     *
     * @param villager the villager to add
     */
    public void addVillager(Villager villager) {
        addEntity(villager);
    }

    /**
     * Gets all areas in the world.
     *
     * @return an unmodifiable list of areas
     */
    public List<Area> getAreas() {
        return new ArrayList<>(areas);
    }

    /**
     * Gets all areas of a specific type.
     *
     * @param type the class type to filter by
     * @param <T> the type parameter
     * @return a list of areas of the specified type
     */
    @SuppressWarnings("unchecked")
    public <T extends Area> List<T> getAreas(Class<T> type) {
        return areas.stream()
                .filter(type::isInstance)
                .map(area -> (T) area)
                .collect(Collectors.toList());
    }

    /**
     * Gets all villages in the world.
     *
     * @return an unmodifiable list of villages
     */
    public List<Village> getVillages() {
        return getAreas(Village.class);
    }

    /**
     * Gets all entities in the world.
     *
     * @return an unmodifiable list of entities
     */
    public List<Entity> getEntities() {
        return new ArrayList<>(entities);
    }

    /**
     * Gets all entities of a specific type.
     *
     * @param type the class type to filter by
     * @param <T> the type parameter
     * @return a list of entities of the specified type
     */
    @SuppressWarnings("unchecked")
    public <T extends Entity> List<T> getEntities(Class<T> type) {
        return entities.stream()
                .filter(type::isInstance)
                .map(entity -> (T) entity)
                .collect(Collectors.toList());
    }

    /**
     * Gets all villagers in the world.
     *
     * @return an unmodifiable list of villagers
     */
    public List<Villager> getVillagers() {
        return getEntities(Villager.class);
    }

    /**
     * Gets all trees in the world.
     *
     * @return a list of all trees in the world
     */
    public List<Tree> getTrees() {
        return worldObjectManager != null ? worldObjectManager.getTrees() : new ArrayList<>();
    }

    /**
     * Gets all stones in the world.
     *
     * @return a list of all stones in the world
     */
    public List<Stone> getStones() {
        return worldObjectManager != null ? worldObjectManager.getStones() : new ArrayList<>();
    }

    /**
     * Gets the world object manager that handles natural resources.
     *
     * @return the world object manager
     */
    public WorldObjectManager getWorldObjectManager() {
        return worldObjectManager;
    }

    /**
     * Removes dead entities from the world.
     */
    public void removeDeadEntities() {
        entities.removeIf(entity -> {
            if (entity instanceof Villager) {
                return !((Villager) entity).isAlive();
            }
            return false; // Keep non-villager entities
        });
    }

    /**
     * Removes dead villagers from the world.
     * @deprecated Use removeDeadEntities() instead
     */
    @Deprecated
    public void removeDeadVillagers() {
        removeDeadEntities();
    }

    /**
     * Gets all buildings across all areas.
     *
     * @return a list of all buildings in the world
     */
    public List<Building> getAllBuildings() {
        return areas.stream()
                .filter(area -> area instanceof Village)
                .map(area -> (Village) area)
                .flatMap(village -> village.getBuildings().stream())
                .collect(Collectors.toList());
    }

    /**
     * Gets all sub-areas across all areas.
     *
     * @return a list of all sub-areas in the world
     */
    public List<Area> getAllSubAreas() {
        return areas.stream()
                .filter(area -> area instanceof Village)
                .map(area -> (Village) area)
                .flatMap(village -> village.getSubAreas().stream())
                .collect(Collectors.toList());
    }

    /**
     * Gets all renderable sub-areas across all areas.
     *
     * @return a list of all renderable sub-areas in the world
     */
    public List<IRenderable> getAllRenderableSubAreas() {
        return areas.stream()
                .filter(area -> area instanceof Village)
                .map(area -> (Village) area)
                .flatMap(village -> village.getSubAreas().stream())
                .filter(subArea -> subArea instanceof IRenderable)
                .map(subArea -> (IRenderable) subArea)
                .collect(Collectors.toList());
    }

    /**
     * Sets the calendar system for time tracking.
     *
     * @param calendar the calendar system
     */
    public void setCalendar(CalendarSystem calendar) {
        this.calendar = calendar;
    }

    /**
     * Gets the calendar system.
     *
     * @return the calendar system
     */
    public CalendarSystem getCalendar() {
        return calendar;
    }

    /**
     * Gets the simulation engine.
     *
     * @return the simulation engine
     */
    public SimulationEngine getSimulationEngine() {
        return engine;
    }

    /**
     * Finds an entity by ID.
     *
     * @param id the entity ID
     * @return the entity, or null if not found
     */
    public Entity findEntityById(long id) {
        for (Entity entity : entities) {
            if (entity.getId() == id) {
                return entity;
            }
        }
        return null;
    }

    /**
     * Finds a villager by ID.
     *
     * @param id the villager ID
     * @return the villager, or null if not found
     */
    public Villager findVillagerById(long id) {
        Entity entity = findEntityById(id);
        return entity instanceof Villager ? (Villager) entity : null;
    }

    /**
     * Finds a building at the specified position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the building at the specified position, or null if none
     */
    public Building findBuildingAt(float x, float y) {
        for (Area area : areas) {
            if (area instanceof Village) {
                Village village = (Village) area;
                for (Building building : village.getBuildings()) {
                    if (x >= building.getX() && x <= building.getX() + building.getWidth() &&
                            y >= building.getY() && y <= building.getY() + building.getHeight()) {
                        return building;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Finds a tree at the specified position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the tree at the specified position, or null if none
     */
    public Tree findTreeAt(float x, float y) {
        return worldObjectManager != null ? worldObjectManager.findTreeAt(x, y) : null;
    }

    /**
     * Finds a stone at the specified position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the stone at the specified position, or null if none
     */
    public Stone findStoneAt(float x, float y) {
        return worldObjectManager != null ? worldObjectManager.findStoneAt(x, y) : null;
    }

    /**
     * Finds an area at the specified position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the area at the specified position, or null if none
     */
    public Area findAreaAt(float x, float y) {
        for (Area area : areas) {
            if (area instanceof Village) {
                Village village = (Village) area;
                if (x >= village.getX() && x <= village.getX() + village.getSizeF() &&
                        y >= village.getY() && y <= village.getY() + village.getSizeF()) {
                    return area;
                }
            }
        }
        return null;
    }

    /**
     * Finds a village by position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the village at the specified position, or null if none
     */
    public Village findVillageAt(float x, float y) {
        Area area = findAreaAt(x, y);
        return area instanceof Village ? (Village) area : null;
    }

    /**
     * Adds an obstacle to the game world.
     *
     * @param obstacle the obstacle to add
     */
    public void addObstacle(IRenderable obstacle) {
        obstacles.add(obstacle);
        // Update pathfinding grid when obstacles are added
        if (pathfindingService != null) {
            pathfindingService.forceGridUpdate();
        }
    }

    /**
     * Adds a wall to the game world.
     *
     * @param wall the wall to add
     */
    public void addWall(Wall wall) {
        addObstacle(wall);
    }

    /**
     * Removes an obstacle from the game world.
     *
     * @param obstacle the obstacle to remove
     */
    public void removeObstacle(IRenderable obstacle) {
        obstacles.remove(obstacle);
        // Update pathfinding grid when obstacles are removed
        if (pathfindingService != null) {
            pathfindingService.forceGridUpdate();
        }
    }

    /**
     * Removes a wall from the game world.
     *
     * @param wall the wall to remove
     */
    public void removeWall(Wall wall) {
        removeObstacle(wall);
    }

    /**
     * Gets all obstacles in the world.
     *
     * @return a list of all obstacles in the world
     */
    public List<IRenderable> getObstacles() {
        return new ArrayList<>(obstacles);
    }

    /**
     * Gets all obstacles of a specific type.
     *
     * @param type the class type to filter by
     * @param <T> the type parameter
     * @return a list of obstacles of the specified type
     */
    @SuppressWarnings("unchecked")
    public <T extends IRenderable> List<T> getObstacles(Class<T> type) {
        return obstacles.stream()
                .filter(type::isInstance)
                .map(obstacle -> (T) obstacle)
                .collect(Collectors.toList());
    }

    /**
     * Gets all walls in the world.
     *
     * @return a list of all walls in the world
     */
    public List<Wall> getWalls() {
        return getObstacles(Wall.class);
    }

    /**
     * Finds a wall at the specified position.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @return the wall at the specified position, or null if none
     */
    public Wall findWallAt(float x, float y) {
        for (IRenderable obstacle : obstacles) {
            if (obstacle instanceof Wall) {
                Wall wall = (Wall) obstacle;
                if (wall.isInside(x, y)) {
                    return wall;
                }
            }
        }
        return null;
    }

    /**
     * Checks if there's a wall collision at the specified rectangle.
     * Used for entity movement collision detection.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     * @return true if there's a collision with any wall
     */
    public boolean hasWallCollision(float x, float y, float width, float height) {
        for (IRenderable obstacle : obstacles) {
            if (obstacle instanceof Wall) {
                Wall wall = (Wall) obstacle;
                if (wall.intersects(x, y, width, height)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Gets the wall that collides with the specified rectangle.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     * @return the colliding wall, or null if none
     */
    public Wall getCollidingWall(float x, float y, float width, float height) {
        for (IRenderable obstacle : obstacles) {
            if (obstacle instanceof Wall) {
                Wall wall = (Wall) obstacle;
                if (wall.intersects(x, y, width, height)) {
                    return wall;
                }
            }
        }
        return null;
    }

    /**
     * Finds a path from start to end coordinates using A* pathfinding.
     *
     * @param startX start world x-coordinate
     * @param startY start world y-coordinate
     * @param endX end world x-coordinate
     * @param endY end world y-coordinate
     * @return list of waypoints representing the path, or empty list if no path found
     */
    public List<Vector2f> findPath(float startX, float startY, float endX, float endY) {
        if (pathfindingService != null) {
            return pathfindingService.findPath(startX, startY, endX, endY);
        }
        return new ArrayList<>();
    }

    /**
     * Checks if there's a direct path between two points (no obstacles).
     *
     * @param startX start world x-coordinate
     * @param startY start world y-coordinate
     * @param endX end world x-coordinate
     * @param endY end world y-coordinate
     * @return true if a direct path exists
     */
    public boolean hasDirectPath(float startX, float startY, float endX, float endY) {
        if (pathfindingService != null) {
            return pathfindingService.hasDirectPath(startX, startY, endX, endY);
        }
        return true; // Assume clear path if no pathfinding service
    }

    /**
     * Checks if a world position is walkable according to pathfinding.
     *
     * @param worldX the world x-coordinate
     * @param worldY the world y-coordinate
     * @return true if the position is walkable
     */
    public boolean isPositionWalkable(float worldX, float worldY) {
        if (pathfindingService != null) {
            return pathfindingService.isWalkable(worldX, worldY);
        }
        return !hasWallCollision(worldX, worldY, 1, 1); // Fallback to wall collision check
    }

    /**
     * Finds the nearest walkable position to the given coordinates.
     *
     * @param worldX the world x-coordinate
     * @param worldY the world y-coordinate
     * @return the nearest walkable position, or null if none found nearby
     */
    public Vector2f findNearestWalkablePosition(float worldX, float worldY) {
        if (pathfindingService != null) {
            return pathfindingService.findNearestWalkablePosition(worldX, worldY);
        }
        return new Vector2f(worldX, worldY); // Fallback to original position
    }

    /**
     * Gets the pathfinding service for advanced pathfinding operations.
     *
     * @return the pathfinding service, or null if not initialized
     */
    public PathfindingService getPathfindingService() {
        return pathfindingService;
    }
}