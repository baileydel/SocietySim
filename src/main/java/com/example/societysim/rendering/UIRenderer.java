package com.example.societysim.rendering;

import com.example.societysim.CalendarSystem;
import com.example.societysim.Tooltip;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.entity.Villager;
import com.example.societysim.job.Job;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import static org.lwjgl.opengl.GL11.*;

/**
 * Renders UI elements including panels, tooltips, and text.
 * Improved text positioning and alignment.
 * Updated to use RenderUtils for rectangle rendering.
 */
public class UIRenderer {
    // Text rendering
    private TextRenderer textRenderer;

    // Constants for UI layout
    private static final float PANEL_PADDING = 10f;
    private static final float TEXT_LEFT_MARGIN = 15f;
    private static final float TEXT_LINE_HEIGHT = 20f;
    private static final float TEXT_SCALE = 0.5f;

    // Window dimensions
    private int windowWidth;
    private int windowHeight;

    // Projection matrix for 2D rendering
    private Matrix4f projectionMatrix;

    /**
     * Creates a new UI renderer.
     *
     * @param windowWidth  the window width
     * @param windowHeight the window height
     */
    public UIRenderer(int windowWidth, int windowHeight) {
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;
        init();
    }

    /**
     * Initializes the renderer.
     */
    private void init() {
        try {
            // Initialize text renderer
            textRenderer = new TextRenderer();

            // Create projection matrix
            updateProjectionMatrix();

            // Initialize rectangle rendering in RenderUtils
            RenderUtils.initRectangleRendering();

        } catch (Exception e) {
            System.err.println("Error initializing UIRenderer: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Updates the projection matrix when window size changes
     */
    private void updateProjectionMatrix() {
        projectionMatrix = new Matrix4f().ortho(
                0, windowWidth,           // left, right
                windowHeight, 0,           // bottom, top (flipped for screen coordinates)
                -1.0f, 1.0f                // near, far
        );
    }

    /**
     * Updates the window dimensions.
     *
     * @param width  the new window width
     * @param height the new window height
     */
    public void updateWindowSize(int width, int height) {
        this.windowWidth = width;
        this.windowHeight = height;
        updateProjectionMatrix();
    }

    /**
     * Renders all UI elements.
     *
     * @param calendar         the calendar system for time display
     * @param fps              the current FPS
     * @param tps              the current ticks per second
     * @param selectedVillager the currently selected villager or null
     * @param selectedBuilding the currently selected building or null
     * @param selectedVillage  the currently selected village or null
     * @param tooltip          the current tooltip to display or null
     */
    public void render(
            CalendarSystem calendar,
            double fps,
            double tps,
            Villager selectedVillager,
            Building selectedBuilding,
            Village selectedVillage,
            Tooltip tooltip) {

        // Enable alpha blending for UI
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // Render info panels
        PanelDimensions panelDims = new PanelDimensions();

        if (selectedVillager != null) {
            panelDims = calculateVillagerPanelDimensions(selectedVillager);
            renderVillagerPanel(10, 120, selectedVillager, panelDims);
        } else if (selectedBuilding != null) {
            panelDims = calculateBuildingPanelDimensions(selectedBuilding);
            renderBuildingPanel(10, 120, selectedBuilding, panelDims);
        } else if (selectedVillage != null) {
            panelDims = calculateVillagePanelDimensions(selectedVillage);
            renderVillagePanel(10, 120, selectedVillage, panelDims);
        }

        // Render FPS, TPS, and time info
        renderInfoPanel(10, 10, calendar, fps, tps, selectedBuilding);

        // Render tooltip if available
        if (tooltip != null) {
            renderTooltip(tooltip);
        }

        // Render text for info panels, tooltips, etc.
        renderText(calendar, fps, tps, selectedVillager, selectedBuilding, selectedVillage, tooltip, panelDims);
    }

    /**
     * Holds dimensions for a panel for consistent sizing between rendering and text drawing
     */
    private static class PanelDimensions {
        float width = 0;
        float height = 0;

        PanelDimensions() {
        }

        PanelDimensions(float width, float height) {
            this.width = width;
            this.height = height;
        }
    }

    /**
     * Calculates the dimensions needed for the villager panel
     */
    private PanelDimensions calculateVillagerPanelDimensions(Villager villager) {
        int lineCount = 3; // Start with title and basic info

        // Job information
        Job job = villager.getCurrentJob();
        if (job != null) {
            lineCount += 5; // Title, description, level, experience, tasks completed
        } else {
            lineCount += 1; // Just "Unemployed"
        }

        // Current task
        if (villager.getTask() != null) {
            lineCount += 2; // Task name and progress
        } else {
            lineCount += 1; // "No active task"
        }

        // Stats - always 5 lines
        lineCount += 5; // Age, health, hunger, stamina, happiness

        // Inventory - header plus items
        lineCount += 1; // Inventory header
        lineCount += villager.getInventory().getStacks().size(); // Items

        float height = (lineCount * TEXT_LINE_HEIGHT) + (2 * PANEL_PADDING);
        float width = 280; // Fixed width for villager panel

        return new PanelDimensions(width, height);
    }

    /**
     * Calculates the dimensions needed for the building panel
     */
    private PanelDimensions calculateBuildingPanelDimensions(Building building) {
        int lineCount = 2; // Building name and basic info

        if (building instanceof Farm) {
            Farm farm = (Farm) building;
            lineCount += 1; // Crop type

            // Farm status
            if (farm.hasProduceReady()) {
                lineCount += 3; // Status, produce count, batches
            } else if (farm.isGrowing()) {
                lineCount += 3; // Status, planted batches, progress
            } else if (farm.canPlant()) {
                lineCount += 2; // Status, seeds needed
            }

            // Yield and controls info
            lineCount += 2;
        } else {
            lineCount += 2; // Standard building + controls info
        }

        float height = (lineCount * TEXT_LINE_HEIGHT) + (2 * PANEL_PADDING);
        float width = 230; // Fixed width for building panel

        return new PanelDimensions(width, height);
    }

    /**
     * Calculates the dimensions needed for the village panel
     */
    private PanelDimensions calculateVillagePanelDimensions(Village village) {
        int lineCount = 3; // Village name, population, buildings count

        // Job statistics header
        lineCount += 1;

        // For simplicity, we'll just account for 2 job types
        // In a real implementation, we would need to get actual job counts from the village
        lineCount += 2;

        float height = (lineCount * TEXT_LINE_HEIGHT) + (2 * PANEL_PADDING);
        float width = 200; // Fixed width for village panel

        return new PanelDimensions(width, height);
    }

    /**
     * Renders a panel showing information about the selected villager.
     *
     * @param x        the x-coordinate of the panel
     * @param y        the y-coordinate of the panel
     * @param villager the villager to display information for
     * @param dims     the panel dimensions
     */
    private void renderVillagerPanel(float x, float y, Villager villager, PanelDimensions dims) {
        // Background panel - semi-transparent dark gray
        Vector4f panelColor = new Vector4f(0.133f, 0.133f, 0.133f, 0.8f);
        RenderUtils.renderRectangle(x, y, dims.width, dims.height, panelColor, projectionMatrix);
    }

    /**
     * Renders a panel showing information about the selected building.
     *
     * @param x        the x-coordinate of the panel
     * @param y        the y-coordinate of the panel
     * @param building the building to display information for
     * @param dims     the panel dimensions
     */
    private void renderBuildingPanel(float x, float y, Building building, PanelDimensions dims) {
        // Background panel - semi-transparent dark gray
        Vector4f panelColor = new Vector4f(0.133f, 0.133f, 0.133f, 0.8f);
        RenderUtils.renderRectangle(x, y, dims.width, dims.height, panelColor, projectionMatrix);

        // If it's a farm, add progress bars
        if (building instanceof Farm) {
            Farm farm = (Farm) building;
            if (farm.isGrowing()) {
                // Position progress bar properly within the panel
                float barY = y + PANEL_PADDING + 5 * TEXT_LINE_HEIGHT; // Position after relevant text

                // Growth progress bar background (gray)
                Vector4f barBgColor = new Vector4f(0.5f, 0.5f, 0.5f, 0.8f);
                RenderUtils.renderRectangle(x + PANEL_PADDING, barY, dims.width - (2 * PANEL_PADDING), 10, barBgColor, projectionMatrix);

                // Growth progress bar fill (green)
                Vector4f barFillColor = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f);
                float progress = (float) farm.getGrowthFraction();
                RenderUtils.renderRectangle(x + PANEL_PADDING, barY, (dims.width - (2 * PANEL_PADDING)) * progress, 10, barFillColor, projectionMatrix);
            }
        }
    }

    /**
     * Renders a panel showing information about the selected village.
     *
     * @param x       the x-coordinate of the panel
     * @param y       the y-coordinate of the panel
     * @param village the village to display information for
     * @param dims    the panel dimensions
     */
    private void renderVillagePanel(float x, float y, Village village, PanelDimensions dims) {
        // Background panel - semi-transparent dark gray
        Vector4f panelColor = new Vector4f(0.133f, 0.133f, 0.133f, 0.8f);
        RenderUtils.renderRectangle(x, y, dims.width, dims.height, panelColor, projectionMatrix);
    }

    /**
     * Renders the basic info panel (FPS, TPS, time).
     *
     * @param x                the x-coordinate of the panel
     * @param y                the y-coordinate of the panel
     * @param calendar         the calendar system for time information
     * @param fps              the current FPS
     * @param tps              the current TPS
     * @param selectedBuilding the currently selected building
     */
    private void renderInfoPanel(float x, float y, CalendarSystem calendar,
                                 double fps, double tps, Building selectedBuilding) {
        // Background panel - semi-transparent dark gray
        Vector4f panelColor = new Vector4f(0.133f, 0.133f, 0.133f, 0.6f);

        // Calculate panel height based on content
        float panelHeight = 80; // Base height for FPS, TPS, date, season

        // Add height for farm mode if needed
        if (selectedBuilding instanceof Farm) {
            panelHeight += 20;
        }

        RenderUtils.renderRectangle(x, y, 300, panelHeight, panelColor, projectionMatrix);
    }

    /**
     * Renders a tooltip.
     *
     * @param tooltip the tooltip to render
     */
    private void renderTooltip(Tooltip tooltip) {
        // Background panel - semi-transparent black
        Vector4f tooltipColor = new Vector4f(0.0f, 0.0f, 0.0f, 0.8f);

        // Get tooltip dimensions
        float tooltipWidth = tooltip.getWidth();
        float tooltipHeight = tooltip.getHeight();
        float tooltipX = tooltip.getX();
        float tooltipY = tooltip.getY();

        // Make sure tooltip stays within screen bounds
        if (tooltipX + tooltipWidth > windowWidth) {
            tooltipX = windowWidth - tooltipWidth;
        }

        if (tooltipY + tooltipHeight > windowHeight) {
            tooltipY = windowHeight - tooltipHeight;
        }

        RenderUtils.renderRectangle(tooltipX, tooltipY, tooltipWidth, tooltipHeight, tooltipColor, projectionMatrix);
    }

    /**
     * Renders text for all UI elements.
     *
     * @param calendar         the calendar system for time display
     * @param fps              the current FPS
     * @param tps              the current ticks per second
     * @param selectedVillager the currently selected villager or null
     * @param selectedBuilding the currently selected building or null
     * @param selectedVillage  the currently selected village or null
     * @param tooltip          the current tooltip to display or null
     * @param panelDims        the dimensions of the currently displayed panel
     */
    private void renderText(
            CalendarSystem calendar,
            double fps,
            double tps,
            Villager selectedVillager,
            Building selectedBuilding,
            Village selectedVillage,
            Tooltip tooltip,
            PanelDimensions panelDims) {

        // Skip if text renderer isn't initialized
        if (textRenderer == null) return;

        // Set up text shader
        textRenderer.getShader().bind();
        textRenderer.getShader().setUniform("projectionMatrix", projectionMatrix);

        Vector4f white = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);

        // Render FPS, TPS, and calendar information
        textRenderer.renderText(String.format("FPS: %.1f", fps), 20, 20, TEXT_SCALE, white);
        textRenderer.renderText(String.format("TPS: %.1f", tps), 20, 40, TEXT_SCALE, white);
        textRenderer.renderText(calendar.getDateString() + " " + calendar.getTimeString(), 20, 60, TEXT_SCALE, white);
        textRenderer.renderText("Season: " + calendar.getSeason(), 20, 80, TEXT_SCALE, white);

        // Render detail panel text
        if (selectedVillager != null) {
            renderVillagerPanelText(10 + TEXT_LEFT_MARGIN, 120 + PANEL_PADDING, selectedVillager);
        }
        // Render building panel text
        else if (selectedBuilding != null) {
            //renderBuildingPanelText(10 + TEXT_LEFT_MARGIN, 120 + PANEL_PADDING, selectedBuilding);
        }
        // Render village panel text
        else if (selectedVillage != null) {
            //renderVillagePanelText(10 + TEXT_LEFT_MARGIN, 120 + PANEL_PADDING, selectedVillage);
        }

        // Render tooltip text
        if (tooltip != null) {
            //renderTooltipText(tooltip);
        }


    }

    /**
     * Renders text for the villager information panel.
     *
     * @param x        the x-coordinate of the text
     * @param y        the y-coordinate of the text
     * @param villager the villager to display information for
     */
    private void renderVillagerPanelText(float x, float y, Villager villager) {
        Vector4f white = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
        Vector4f lightGray = new Vector4f(0.8f, 0.8f, 0.8f, 1.0f);
        Vector4f lightGreen = new Vector4f(0.5f, 1.0f, 0.5f, 1.0f);

        // Title with larger text
        textRenderer.renderText("Villager Details", x, y, TEXT_SCALE * 1.2f, lightGreen);
        y += TEXT_LINE_HEIGHT;

        // Job information
        Job job = villager.getCurrentJob();
        if (job != null) {
            textRenderer.renderText("Job: " + job.getTitle(), x, y, TEXT_SCALE, white);
            y += TEXT_LINE_HEIGHT;

            // Description - wrap if too long
            String description = job.getDescription();
            if (description.length() > 40) {
                // Simple text wrapping - not perfect but helps
                int splitPoint = description.lastIndexOf(' ', 40);
                if (splitPoint > 0) {
                    textRenderer.renderText(description.substring(0, splitPoint), x, y, TEXT_SCALE, lightGray);
                    y += TEXT_LINE_HEIGHT;
                    textRenderer.renderText(description.substring(splitPoint + 1), x, y, TEXT_SCALE, lightGray);
                    y += TEXT_LINE_HEIGHT;
                } else {
                    textRenderer.renderText(description, x, y, TEXT_SCALE, lightGray);
                    y += TEXT_LINE_HEIGHT;
                }
            } else {
                textRenderer.renderText(description, x, y, TEXT_SCALE, lightGray);
                y += TEXT_LINE_HEIGHT;
            }

            textRenderer.renderText("Level: " + job.getLevel(), x, y, TEXT_SCALE, white);
            y += TEXT_LINE_HEIGHT;

            // Experience with visual indicator of progress
            int exp = job.getExperience();
            int expForNextLevel = (job.getLevel() * 100);
            int expFromLastLevel = (job.getLevel() - 1) * 100;
            int currentLevelExp = exp - expFromLastLevel;
            int neededForLevel = expForNextLevel - expFromLastLevel;

            String expProgress = String.format("Experience: %d/%d", currentLevelExp, neededForLevel);
            textRenderer.renderText(expProgress, x, y, TEXT_SCALE, white);
            y += TEXT_LINE_HEIGHT;

            textRenderer.renderText("Tasks Completed: " + job.getTasksCompleted(), x, y, TEXT_SCALE, white);
            y += TEXT_LINE_HEIGHT;
        } else {
            textRenderer.renderText("Job: Unemployed", x, y, TEXT_SCALE, white);
            y += TEXT_LINE_HEIGHT;
        }

        // Current task
        if (villager.getTask() != null) {
            // Section header
            textRenderer.renderText("Current Task:", x, y, TEXT_SCALE, lightGreen);
            y += TEXT_LINE_HEIGHT;

            textRenderer.renderText(villager.getTask().getName(), x, y, TEXT_SCALE, white);
            y += TEXT_LINE_HEIGHT;

            float progress = (float) villager.getTask().getProgressFraction() * 100;
            textRenderer.renderText(String.format("Progress: %.1f%%", progress), x, y, TEXT_SCALE, white);
            y += TEXT_LINE_HEIGHT;
        } else {
            textRenderer.renderText("No active task", x, y, TEXT_SCALE, lightGray);
            y += TEXT_LINE_HEIGHT;
        }

        // Stats section
        textRenderer.renderText("Statistics:", x, y, TEXT_SCALE, lightGreen);
        y += TEXT_LINE_HEIGHT;

        textRenderer.renderText(String.format("Age: %.1f yrs", villager.getAgeYears()), x, y, TEXT_SCALE, white);
        y += TEXT_LINE_HEIGHT;
    }

    public void cleanup() {


        if (textRenderer != null) {
            textRenderer.cleanup();
        }


    }
}