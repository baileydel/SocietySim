package com.example.societysim.ui;

import com.example.societysim.ai.Brain;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.CalendarSystem;
import com.example.societysim.entity.Villager;
import com.example.societysim.objects.Stone;
import com.example.societysim.objects.Tree;
import com.example.societysim.rendering.RenderUtils;
import com.example.societysim.rendering.TextRenderer;
import com.example.societysim.rendering.WorldRenderer;
import com.example.societysim.tasks.Task;
import com.example.societysim.ui.components.Button;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.List;

import static org.lwjgl.opengl.GL11.*;

/**
 * Renders UI elements including tooltips and text.
 * Uses the new batched TextRenderer.
 * Updated to support time control UI elements and expose the TextRenderer.
 */
public class UIRenderer {
    // Batched text renderer
    private TextRenderer textRenderer;
    
    // World renderer for textured rendering
    private WorldRenderer worldRenderer;
    
    // Container grid renderer for inventories
    private IContainerGridRenderer gridRenderer;

    // Window dimensions
    private int windowWidth;
    private int windowHeight;

    // Projection matrix
    private Matrix4f projectionMatrix;

    // UI element colors
    private static final Vector4f WHITE = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    private static final Vector4f GOLD = new Vector4f(1.0f, 0.843f, 0.0f, 1.0f);
    private static final Vector4f LIGHT_GRAY = new Vector4f(0.75f, 0.75f, 0.75f, 1.0f);
    private static final Vector4f BLUE = new Vector4f(0.0f, 0.5f, 1.0f, 1.0f);
    private static final Vector4f GREEN = new Vector4f(0.0f, 0.8f, 0.0f, 1.0f);
    private static final Vector4f RED = new Vector4f(1.0f, 0.2f, 0.2f, 1.0f);

    // Task info display settings
    private static final Vector4f TASK_INFO_BG_COLOR = new Vector4f(0.0f, 0.0f, 0.0f, 0.6f);
    private static final Vector4f TASK_PROGRESS_BG_COLOR = new Vector4f(0.5f, 0.5f, 0.5f, 0.8f);
    private static final Vector4f TASK_PROGRESS_FILL_COLOR = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f);
    private static final float TASK_PROGRESS_BAR_HEIGHT = 10.0f;
    private static final float TASK_INFO_PADDING = 5.0f;

    // Task queue panel settings (right side)
    private static final Vector4f TASK_QUEUE_BG_COLOR = new Vector4f(0.1f, 0.1f, 0.1f, 0.8f);
    private static final Vector4f TASK_QUEUE_HEADER_BG_COLOR = new Vector4f(0.2f, 0.2f, 0.2f, 0.9f);
    private static final float TASK_QUEUE_WIDTH = 250.0f;
    private static final float TASK_QUEUE_PADDING = 10.0f;
    private static final float TASK_QUEUE_ITEM_HEIGHT = 35.0f;
    private static final int MAX_VISIBLE_TASKS = 10;
    private static final float RIGHT_MARGIN = 5.0f; // Small margin from right edge of screen

    public UIRenderer(int windowWidth, int windowHeight) {
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;
        init();
    }
    
    public UIRenderer(int windowWidth, int windowHeight, WorldRenderer worldRenderer) {
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;
        this.worldRenderer = worldRenderer;
        init();
    }

    private void init() {
        try {
            // 1) Create text renderer
            textRenderer = new TextRenderer();

            // 2) Compute initial projection matrix and push to textRenderer
            updateProjectionMatrix();

            // 3) Init rectangle rendering
            RenderUtils.initRectangleRendering();
            
            // 4) Create container grid renderer (if world renderer is available)
            if (worldRenderer != null) {
                gridRenderer = new IContainerGridRenderer(textRenderer, worldRenderer);
            }

        } catch (Exception e) {
            System.err.println("Error initializing UIRenderer: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void updateProjectionMatrix() {
        // Build an orthographic projection for screen-space 2D
        projectionMatrix = new Matrix4f().ortho(
                0, windowWidth,            // left, right
                windowHeight, 0,           // bottom, top (inverted Y)
                -1.0f, 1.0f                // near, far
        );
        if (textRenderer != null) {
            textRenderer.setProjectionMatrix(projectionMatrix);
        }
    }

    public void updateWindowSize(int width, int height) {
        this.windowWidth = width;
        this.windowHeight = height;
        updateProjectionMatrix();
    }

    /**
     * Renders all UI elements.
     *
     * @param calendar the calendar system for time display
     * @param fps current frames per second
     * @param tps current ticks per second
     * @param selectedVillager the currently selected villager
     * @param selectedBuilding the currently selected building
     * @param selectedVillage the currently selected village
     * @param selectedTree the currently selected tree
     * @param selectedStone the currently selected stone
     * @param tooltip the current tooltip
     * @param buttons list of UI buttons
     */
    public void render(
            CalendarSystem calendar,
            double fps,
            double tps,
            Villager selectedVillager,
            Building selectedBuilding,
            Village selectedVillage,
            Tree selectedTree,
            Stone selectedStone,
            Tooltip tooltip,
            List<Button> buttons
    ) {
        // Enable blending for UI
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);


        // Render date and time
        renderCalendar(calendar);

        // Render buttons
        for (Button button : buttons) {
            renderButton(button);
        }

        // Draw tooltip if present
        if (tooltip != null) {
            renderTooltip(tooltip);
        }

        // Render task info for selected villager
        if (selectedVillager != null) {
            renderVillagerTaskInfo(selectedVillager);

            // Render task queue visualization for selected villager
            renderTaskQueuePanel(selectedVillager);
            
            // Render villager inventory
            renderVillagerInventory(selectedVillager);
        }

        // Render info for selected tree
        if (selectedTree != null) {
            renderTreeInfo(selectedTree);
        }

        // Render info for selected stone
        if (selectedStone != null) {
            renderStoneInfo(selectedStone);
        }
    }


    private void renderCalendar(CalendarSystem calendar) {
        if (calendar == null) return;

        float textScale = 0.5f;
        float leftMargin = 10.0f;

        // Get calendar information
        String dateStr = calendar.getDateString();
        String timeStr = calendar.getTimeString();
        String seasonStr = calendar.getSeason();
        int ticksPerMinute = calendar.getTicksPerMinute();

        // Format the strings
        String dateText = "Date: " + dateStr;
        String timeText = "Time: " + timeStr;
        String seasonText = "Season: " + seasonStr;
        String rateText = String.format("Time Rate: 1 min / %d ticks", ticksPerMinute);

        // Position the text in the top-left corner
        float x = leftMargin;
        float dateY = 20.0f;
        float timeY = 40.0f;
        float seasonY = 60.0f;
        float rateY = 80.0f;

        // Render the text
        textRenderer.renderText(dateText, x, dateY, textScale, LIGHT_GRAY);
        textRenderer.renderText(timeText, x, timeY, textScale, LIGHT_GRAY);
        textRenderer.renderText(seasonText, x, seasonY, textScale, LIGHT_GRAY);
        textRenderer.renderText(rateText, x, rateY, textScale, LIGHT_GRAY);
    }

    /**
     * Renders a UI button.
     *
     * @param button the button to render
     */
    private void renderButton(Button button) {
        // Skip rendering if button is not visible
        if (!button.isVisible()) {
            return;
        }

        // Render button background
        RenderUtils.renderRectangle(
                button.getX(), button.getY(),
                button.getWidth(), button.getHeight(),
                button.getCurrentColor(), projectionMatrix
        );

        // Render button border
        RenderUtils.renderOutline(
                button.getX(), button.getY(),
                button.getWidth(), button.getHeight(),
                button.getBorderColor(), projectionMatrix, 1.0f
        );

        // Render button text
        float textScale = button.getTextSize();
        float textX = button.getX() + (button.getWidth() - textRenderer.calculateTextWidth(button.getText(), textScale)) / 2;
        float textY = button.getY() + (button.getHeight() - 20.0f) / 2;

        textRenderer.renderText(
                button.getText(),
                textX,
                textY,
                textScale,
                button.getTextColor()
        );
    }

    public void renderTooltip(Tooltip tt) {
        if (tt == null) return;

        float tx = tt.getX(), ty = tt.getY();

        // Ensure tooltip stays within window bounds
        if (tx + 300 > windowWidth) tx = windowWidth - 300;
        if (ty + (tt.getLines().size() * 20) > windowHeight) ty = windowHeight - (tt.getLines().size() * 20);

        float tooltipWidth = 0;
        float lineHeight = 20.0f;

        // Calculate the tooltip width based on the longest line
        for (String line : tt.getLines()) {
            float lineWidth = line.length() * 8.0f; // Approximation
            tooltipWidth = Math.max(tooltipWidth, lineWidth);
        }

        // Render tooltip text
        float textScale = 0.5f;
        for (int i = 0; i < tt.getLines().size(); i++) {
            Vector4f textColor = (i == 0) ? GOLD : WHITE;

            textRenderer.renderText(
                    tt.getLines().get(i),
                    tx,
                    ty + i * lineHeight,
                    textScale,
                    textColor
            );
        }
    }

    /**
     * Renders task information for the selected villager.
     * This includes a progress bar and details about the current task.
     *
     * @param villager the selected villager
     */
    private void renderVillagerTaskInfo(Villager villager) {
        // Get the villager's current task (prioritizing brain task over legacy task)
        Task currentTask = villager.getBrain().getCurrentTask();
        if (currentTask == null) {
            currentTask = villager.getTask();
        }

        // Only render if there's an active task
        if (currentTask != null && !currentTask.isComplete()) {
            float progress = (float) currentTask.getProgressFraction();
            String taskName = currentTask.getName();

            // Position at the bottom center of the screen
            float infoWidth = 300.0f;
            float infoHeight = 60.0f;
            float x = (windowWidth - infoWidth) / 2;
            float y = windowHeight - infoHeight - 10.0f;

            // Render background panel
            RenderUtils.renderRectangle(
                    x, y, infoWidth, infoHeight,
                    TASK_INFO_BG_COLOR, projectionMatrix
            );

            // Render task title
            float textScale = 0.6f;
            textRenderer.renderText(
                    "Current Task: " + taskName,
                    x + TASK_INFO_PADDING,
                    y + TASK_INFO_PADDING,
                    textScale,
                    GOLD
            );

            // Render progress text
            String progressText = String.format("Progress: %.1f%%", progress * 100);
            textRenderer.renderText(
                    progressText,
                    x + TASK_INFO_PADDING,
                    y + TASK_INFO_PADDING + 25.0f,
                    textScale,
                    WHITE
            );

            // Add location status for location-based tasks
            if (currentTask.hasRequiredLocation()) {
                String locationStatus = currentTask.isAtRequiredLocation(villager)
                        ? "At required location"
                        : "Moving to required location";

                textRenderer.renderText(
                        locationStatus,
                        x + infoWidth - 150.0f,
                        y + TASK_INFO_PADDING + 25.0f,
                        textScale * 0.8f,
                        currentTask.isAtRequiredLocation(villager) ? GOLD : LIGHT_GRAY
                );
            }

            // Render progress bar
            float progressBarWidth = infoWidth - (TASK_INFO_PADDING * 2);
            RenderUtils.renderProgressBar(
                    x + TASK_INFO_PADDING,
                    y + infoHeight - TASK_PROGRESS_BAR_HEIGHT - TASK_INFO_PADDING,
                    progressBarWidth,
                    TASK_PROGRESS_BAR_HEIGHT,
                    progress,
                    TASK_PROGRESS_BG_COLOR,
                    TASK_PROGRESS_FILL_COLOR,
                    projectionMatrix
            );
        }
    }

    /**
     * Renders the task queue panel for the selected villager.
     * This visualizes the brain's task queue to show task prioritization.
     *
     * @param villager the selected villager
     */
    private void renderTaskQueuePanel(Villager villager) {
        Brain brain = villager.getBrain();
        if (brain == null) return;

        // Get task queue information from brain
        List<Brain.TaskEntry> taskQueue = brain.getTaskQueueForDisplay();
        Task currentTask = brain.getCurrentTask();
        int currentTaskPriority = brain.getCurrentTaskPriority();

        // Position on the right side of the screen (fixed position)
        float x = windowWidth - TASK_QUEUE_WIDTH - RIGHT_MARGIN;
        float y = 80.0f; // Start below the FPS/TPS counters

        // Calculate panel height based on tasks (with min and max height)
        int visibleTasks = Math.min(MAX_VISIBLE_TASKS, Math.max(1, taskQueue.size() + (currentTask != null ? 1 : 0)));
        float headerHeight = 40.0f;
        float itemsHeight = visibleTasks * TASK_QUEUE_ITEM_HEIGHT;
        float panelHeight = headerHeight + itemsHeight + (TASK_QUEUE_PADDING * 2);

        // Render panel background with border for right side panel
        RenderUtils.renderRectangle(
                x, y,
                TASK_QUEUE_WIDTH, panelHeight,
                TASK_QUEUE_BG_COLOR, projectionMatrix
        );

        // Add a border to make it stand out on the right side
        RenderUtils.renderOutline(
                x, y,
                TASK_QUEUE_WIDTH, panelHeight,
                GOLD, projectionMatrix, 2.0f
        );

        // Render header
        RenderUtils.renderRectangle(
                x, y,
                TASK_QUEUE_WIDTH, headerHeight,
                TASK_QUEUE_HEADER_BG_COLOR, projectionMatrix
        );

        // Render header text
        float textScale = 0.6f;
        textRenderer.renderText(
                "Task Queue View",
                x + TASK_QUEUE_PADDING,
                y + TASK_QUEUE_PADDING,
                textScale,
                GOLD
        );

        // Draw header line
        RenderUtils.renderRectangle(
                x, y + headerHeight - 1,
                TASK_QUEUE_WIDTH, 1,
                WHITE, projectionMatrix
        );

        // Render column headers
        float taskColX = x + TASK_QUEUE_PADDING;
        float priorityColX = x + TASK_QUEUE_WIDTH - 70.0f;

        textRenderer.renderText(
                "Task Name",
                taskColX,
                y + headerHeight - TASK_QUEUE_PADDING - 5.0f,
                textScale * 0.9f,
                WHITE
        );

        textRenderer.renderText(
                "Priority",
                priorityColX,
                y + headerHeight - TASK_QUEUE_PADDING - 5.0f,
                textScale * 0.9f,
                WHITE
        );

        // Start y position for task items
        float itemY = y + headerHeight;

        // Render current task first if present
        if (currentTask != null) {
            // Draw highlight for current task
            RenderUtils.renderRectangle(
                    x, itemY,
                    TASK_QUEUE_WIDTH, TASK_QUEUE_ITEM_HEIGHT,
                    new Vector4f(0.0f, 0.4f, 0.0f, 0.5f), projectionMatrix
            );

            // Task name with "ACTIVE" indicator
            textRenderer.renderText(
                    currentTask.getName() + " [ACTIVE]",
                    taskColX,
                    itemY + (TASK_QUEUE_ITEM_HEIGHT / 2) - 8.0f,
                    textScale * 0.8f,
                    GREEN
            );

            // Priority
            textRenderer.renderText(
                    Integer.toString(currentTaskPriority),
                    priorityColX,
                    itemY + (TASK_QUEUE_ITEM_HEIGHT / 2) - 8.0f,
                    textScale * 0.8f,
                    GREEN
            );

            // Move to next position
            itemY += TASK_QUEUE_ITEM_HEIGHT;
        }

        // Render other tasks in queue
        for (int i = 0; i < taskQueue.size() && i < MAX_VISIBLE_TASKS - (currentTask != null ? 1 : 0); i++) {
            Brain.TaskEntry entry = taskQueue.get(i);

            // Alternate row colors
            if (i % 2 == 0) {
                RenderUtils.renderRectangle(
                        x, itemY,
                        TASK_QUEUE_WIDTH, TASK_QUEUE_ITEM_HEIGHT,
                        new Vector4f(0.15f, 0.15f, 0.15f, 0.5f), projectionMatrix
                );
            }

            // Task name
            textRenderer.renderText(
                    entry.getTask().getName(),
                    taskColX,
                    itemY + (TASK_QUEUE_ITEM_HEIGHT / 2) - 8.0f,
                    textScale * 0.8f,
                    WHITE
            );

            // Priority with color based on value
            Vector4f priorityColor = getPriorityColor(entry.getPriority());
            textRenderer.renderText(
                    Integer.toString(entry.getPriority()),
                    priorityColX,
                    itemY + (TASK_QUEUE_ITEM_HEIGHT / 2) - 8.0f,
                    textScale * 0.8f,
                    priorityColor
            );

            // Move to next position
            itemY += TASK_QUEUE_ITEM_HEIGHT;
        }

        // If there are more tasks than we can display, show a message
        if (taskQueue.size() > MAX_VISIBLE_TASKS - (currentTask != null ? 1 : 0)) {
            int remaining = taskQueue.size() - (MAX_VISIBLE_TASKS - (currentTask != null ? 1 : 0));
            textRenderer.renderText(
                    "+" + remaining + " more tasks",
                    x + TASK_QUEUE_WIDTH / 2 - 50.0f,
                    itemY + 5.0f,
                    textScale * 0.7f,
                    LIGHT_GRAY
            );
        }
    }

    /**
     * Gets an appropriate color for a task priority.
     *
     * @param priority the priority value
     * @return the color for the priority
     */
    private Vector4f getPriorityColor(int priority) {
        if (priority >= 80) {
            return RED;         // High priority - red
        } else if (priority >= 50) {
            return GOLD;        // Medium priority - gold
        } else if (priority >= 30) {
            return LIGHT_GRAY;  // Low priority - light gray
        } else {
            return BLUE;        // Very low priority - blue
        }
    }

    /**
     * Renders a path with a circle at the end between two points.
     * Used to indicate direction of movement.
     *
     * @param startX start x-coordinate
     * @param startY start y-coordinate
     * @param endX end x-coordinate
     * @param endY end y-coordinate
     * @param color path color (RGBA)
     * @param transformMatrix projection-view matrix
     * @param lineWidth line width in pixels
     */
    private void renderDirectionalPath(float startX, float startY, float endX, float endY, Vector4f color,
                                       Matrix4f transformMatrix, float lineWidth) {
        // Draw dashed path line
        RenderUtils.renderPath(startX, startY, endX, endY, color, transformMatrix, lineWidth, 10.0f, 5.0f);

        // Draw circle at the end
        float circleRadius = 5.0f;
        RenderUtils.renderFilledCircle(endX, endY, circleRadius, 12, color, transformMatrix);
    }

    /**
     * Renders information about the selected tree.
     *
     * @param tree the selected tree
     */
    private void renderTreeInfo(Tree tree) {
        // Position at the bottom center of the screen
        float infoWidth = 300.0f;
        float infoHeight = 60.0f;
        float x = (windowWidth - infoWidth) / 2;
        float y = windowHeight - infoHeight - 10.0f;

        // Render background panel
        RenderUtils.renderRectangle(
                x, y, infoWidth, infoHeight,
                new Vector4f(0.0f, 0.3f, 0.0f, 0.8f), // Green background for trees
                projectionMatrix
        );

        // Render tree title
        float textScale = 0.6f;
        textRenderer.renderText(
                "Tree (" + tree.getGrowthStage().toString() + ")",
                x + 10.0f,
                y + 10.0f,
                textScale,
                GOLD
        );

        // Render health info
        String healthText = String.format("Health: %d/%d", tree.getHealth(), tree.getMaxHealth());
        textRenderer.renderText(
                healthText,
                x + 10.0f,
                y + 30.0f,
                textScale,
                WHITE
        );

        // Render harvest info
        String harvestText = tree.isHarvestable()
                ? "Ready to harvest"
                : "Not ready for harvesting";
        Vector4f harvestColor = tree.isHarvestable() ? GREEN : LIGHT_GRAY;

        textRenderer.renderText(
                harvestText,
                x + infoWidth - 150.0f,
                y + 30.0f,
                textScale * 0.8f,
                harvestColor
        );
    }

    /**
     * Renders information about the selected stone.
     *
     * @param stone the selected stone
     */
    private void renderStoneInfo(Stone stone) {
        // Position at the bottom center of the screen
        float infoWidth = 300.0f;
        float infoHeight = 60.0f;
        float x = (windowWidth - infoWidth) / 2;
        float y = windowHeight - infoHeight - 10.0f;

        // Render background panel
        RenderUtils.renderRectangle(
                x, y, infoWidth, infoHeight,
                new Vector4f(0.2f, 0.2f, 0.3f, 0.8f), // Gray-blue background for stones
                projectionMatrix
        );

        // Render stone title
        float textScale = 0.6f;
        textRenderer.renderText(
                "Stone (" + stone.getSizeEnum().toString() + ")",
                x + 10.0f,
                y + 10.0f,
                textScale,
                GOLD
        );

        // Render health info
        String healthText = String.format("Health: %d/%d", stone.getHealth(), stone.getMaxHealth());
        textRenderer.renderText(
                healthText,
                x + 10.0f,
                y + 30.0f,
                textScale,
                WHITE
        );

        // Render mining info
        String miningText = stone.isHarvestable()
                ? "Ready to mine"
                : "Depleted";
        Vector4f miningColor = stone.isHarvestable() ? GREEN : LIGHT_GRAY;

        textRenderer.renderText(
                miningText,
                x + infoWidth - 150.0f,
                y + 30.0f,
                textScale * 0.8f,
                miningColor
        );
    }

    /**
     * Renders the inventory of the selected villager.
     * 
     * @param villager the selected villager
     */
    private void renderVillagerInventory(Villager villager) {
        if (gridRenderer == null || villager.getInventory().getStacks().isEmpty()) {
            return;
        }
        
        // Position inventory on the left side of the screen
        float inventoryX = 10.0f;
        float inventoryY = windowHeight - 200.0f; // Bottom left, with some margin
        
        // Render inventory with title
        gridRenderer.renderGridWithTitle(
            villager.getInventory(), 
            "Inventory", 
            inventoryX, 
            inventoryY, 
            projectionMatrix
        );
    }

    /**
     * Gets the text renderer.
     *
     * @return the text renderer
     */
    public TextRenderer getTextRenderer() {
        return textRenderer;
    }

    public void cleanup() {
        if (textRenderer != null) {
            textRenderer.cleanup();
        }
    }
}