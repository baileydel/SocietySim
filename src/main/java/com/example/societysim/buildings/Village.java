package com.example.societysim.buildings;

import com.example.societysim.engine.Camera;
import com.example.societysim.engine.ITickable;
import com.example.societysim.entity.Villager;
import com.example.societysim.job.JobManager;
import com.example.societysim.rendering.IRenderable;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.ui.Selectable;
import com.example.societysim.ui.Tooltip;
import com.example.societysim.world.Area;
import com.example.societysim.world.GameWorld;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;


/**
 * Represents a village that contains buildings and villagers.
 * Now extends Area to allow containing other areas and buildings.
 */
public class Village extends Area implements ITickable, IRenderable, Selectable {
    private int population;
    private final List<Villager> villagers = new ArrayList<>();
    private final JobManager jobManager;

    private GameWorld gameWorld;

    // Cached values for rendering
    private Vector4f color = new Vector4f(0.2f, 0.2f, 0.2f, 0.1f); // Very transparent dark gray
    private Vector4f borderColor = new Vector4f(1.0f, 1.0f, 1.0f, 0.5f); // Semi-transparent white
    private Vector4f selectedBorderColor = new Vector4f(1.0f, 1.0f, 0.0f, 0.8f); // Gold for selected

    /**
     * Creates a new village at the specified position.
     *
     * @param name the village name
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param size the village size (width and height)
     * @param initialPopulation the initial population
     */
    public Village(String name, double x, double y, double size, int initialPopulation) {
        super(name, (float) x, (float) y, (float) size, (float) size);
        this.population = initialPopulation;

        // Create job manager for this village
        this.jobManager = new JobManager(this);
    }

    /**
     * Adds a building to this village as a sub-area.
     * Checks for overlaps with existing buildings before adding.
     *
     * @param building the building to add
     * @return true if the building was added successfully, false if it would overlap
     */
    public boolean addBuilding(Building building) {
        if (building == null) {
            return false;
        }

        // Check if the building would overlap with any existing buildings
        List<Building> existingBuildings = getBuildings();
        if (building.overlapsWithAny(existingBuildings)) {
            System.out.println("Cannot place building '" + building.getName() + "' - it would overlap with existing buildings");
            return false;
        }

        // Check if the building is within the village bounds
        if (!contains(building.getX(), building.getY()) || 
            !contains(building.getX() + building.getWidth(), building.getY() + building.getHeight())) {
            System.out.println("Cannot place building '" + building.getName() + "' - it extends outside village bounds");
            return false;
        }

        super.addSubArea(building);
        System.out.println("Successfully placed building '" + building.getName() + "' at (" + building.getX() + ", " + building.getY() + ")");
        return true;
    }

    /**
     * Gets all buildings in this village.
     * Since buildings are now areas, this filters sub-areas that are Buildings.
     *
     * @return a list of all buildings
     */
    public List<Building> getBuildings() {
        List<Building> buildings = new ArrayList<>();
        for (Area subArea : getSubAreas()) {
            if (subArea instanceof Building) {
                buildings.add((Building) subArea);
            }
        }
        return buildings;
    }

    /**
     * Adds a villager to this village.
     *
     * @param villager the villager to add
     */
    public void addVillager(Villager villager) {
        if (!villagers.contains(villager)) {
            villagers.add(villager);
        }
    }

    /**
     * Removes a villager from this village.
     *
     * @param villager the villager to remove
     * @return true if the villager was removed
     */
    public boolean removeVillager(Villager villager) {
        return villagers.remove(villager);
    }

    /**
     * Gets all villagers in this village.
     *
     * @return list of villagers
     */
    public List<Villager> getVillagers() {
        return new ArrayList<>(villagers);
    }

    /**
     * Gets the job manager for this village.
     *
     * @return the job manager
     */
    public JobManager getJobManager() {
        return jobManager;
    }

    @Override
    public void tick() {
        // Tick the job manager
        jobManager.tick();

        // Tick all sub-areas (including buildings)
        for (Area subArea : getSubAreas()) {
            if (subArea instanceof ITickable) {
                ((ITickable) subArea).tick();
            }
        }

        // Legacy population growth (will be replaced by proper demographic system)
        population++;
    }

    /**
     * Checks if a point is inside this village.
     *
     * @param worldX the x-coordinate in world space
     * @param worldY the y-coordinate in world space
     * @return true if the point is inside the village
     */
    public boolean isInside(float worldX, float worldY) {
        return contains(worldX, worldY);
    }

    /**
     * Checks if the mouse is over this village.
     *
     * @param mouseX the mouse x-coordinate in screen space
     * @param mouseY the mouse y-coordinate in screen space
     * @param camera the camera for coordinate transforms
     * @return true if the mouse is over this village
     */
    public boolean isMouseOver(double mouseX, double mouseY, Camera camera) {
        float worldX = camera.screenToWorldX((float) mouseX);
        float worldY = camera.screenToWorldY((float) mouseY);
        return isInside(worldX, worldY);
    }

    /**
     * Creates a tooltip for this village.
     *
     * @param mouseX the mouse x-coordinate
     * @param mouseY the mouse y-coordinate
     * @return a tooltip with village information
     */
    public Tooltip createTooltip(float mouseX, float mouseY) {
        Tooltip tooltip = new Tooltip(mouseX + 10, mouseY);

        // Add village information
        tooltip.addLine(getName());
        tooltip.addLine("Buildings: " + getBuildings().size());
        tooltip.addLine("Sub-areas: " + getSubAreas().size());

        // Add job statistics if available
        Map<String, Integer> jobCounts = jobManager.getJobCounts();
        if (!jobCounts.isEmpty()) {
            tooltip.addLine("Jobs:");
            for (Map.Entry<String, Integer> entry : jobCounts.entrySet()) {
                if (entry.getValue() > 0) {
                    tooltip.addLine("  " + entry.getKey() + ": " + entry.getValue());
                }
            }
        }

        return tooltip;
    }

    /**
     * Sets the game world reference.
     *
     * @param gameWorld the game world
     */
    public void setGameWorld(GameWorld gameWorld) {
        this.gameWorld = gameWorld;
    }

    /**
     * Gets the game world reference.
     *
     * @return the game world
     */
    public GameWorld getGameWorld() {
        return gameWorld;
    }

    // IRenderable implementation

    @Override
    public float[] getVertices() {
        // Simple square for the village bounds
        return new float[] {
                0, 0, 0,                    // Top-left
                getWidth(), 0, 0,           // Top-right
                getWidth(), getHeight(), 0, // Bottom-right
                0, getHeight(), 0           // Bottom-left
        };
    }

    @Override
    public int[] getIndices() {
        // Two triangles forming a square
        return new int[] {
                0, 1, 2,  // First triangle
                0, 2, 3   // Second triangle
        };
    }

    @Override
    public Vector4f getColor(boolean isSelected) {
        // Return appropriate color based on selection state
        if (isSelected) {
            return new Vector4f(0.3f, 0.3f, 0.3f, 0.2f); // Highlighted version
        }

        // Default is a very transparent overlay to show village boundary
        return color; // Almost transparent dark gray
    }

    @Override
    public float[] getPosition() {
        return new float[] {getX(), getY(), 0.0f};
    }

    @Override
    public float[] getSize() {
        return new float[] {getWidth(), getHeight(), 0.0f};
    }

    @Override
    public RenderableType getType() {
        return RenderableType.BUILDING; // Villages are treated as special buildings
    }

    @Override
    public void customRender(WorldRenderer renderer, boolean isSelected) {
        // Render village border
        Vector4f borderColor = isSelected
                ? selectedBorderColor  // Gold for selected
                : this.borderColor;    // White for normal

        float borderWidth = isSelected ? 3.0f : 2.0f;

        // Render border outline
        renderer.renderOutline(getX(), getY(), getWidth(), getHeight(), borderColor, borderWidth);

        // Render village name at the top center
        // This would require text rendering capabilities in WorldRenderer
        // For now, this is handled by the UI system
    }

    // Getters
    public float getSizeF() { return getWidth(); }

    // Additional getters for the rendering properties
    public Vector4f getColor() { return color; }

    // Setters for the rendering properties
    public void setColor(Vector4f color) { this.color = color; }

    // Selectable implementation

    @Override
    public String getDisplayName() {
        return getName() + " (" + villagers.size() + " villagers)";
    }

    @Override
    public String getSelectionType() {
        return "Village";
    }

    @Override
    public String getSelectionInfo() {
        StringBuilder info = new StringBuilder();
        info.append("Buildings: ").append(getBuildings().size());
        info.append(" | Villagers: ").append(villagers.size());
        info.append(" | Sub-areas: ").append(getSubAreas().size());
        
        // Add job statistics if available
        Map<String, Integer> jobCounts = jobManager.getJobCounts();
        if (!jobCounts.isEmpty()) {
            int totalJobs = jobCounts.values().stream().mapToInt(Integer::intValue).sum();
            info.append(" | Jobs: ").append(totalJobs);
        }
        
        return info.toString();
    }
}