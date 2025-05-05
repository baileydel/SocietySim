package com.example.societysim.rendering;

import com.example.societysim.CalendarSystem;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.entity.Villager;
import com.example.societysim.ui.Tooltip;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import static org.lwjgl.opengl.GL11.*;

/**
 * Renders UI elements including tooltips and text.
 * Uses the new batched TextRenderer.
 */
public class UIRenderer {
    // Batched text renderer
    private TextRenderer textRenderer;

    // Window dimensions
    private int windowWidth;
    private int windowHeight;

    // Projection matrix
    private Matrix4f projectionMatrix;

    // UI element colors
    private static final Vector4f WHITE = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    private static final Vector4f GOLD = new Vector4f(1.0f, 0.843f, 0.0f, 1.0f);
    private static final Vector4f LIGHT_GRAY = new Vector4f(0.75f, 0.75f, 0.75f, 1.0f);

    public UIRenderer(int windowWidth, int windowHeight) {
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;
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

    public void render(
            CalendarSystem calendar,
            double fps,
            double tps,
            Villager selectedVillager,
            Building selectedBuilding,
            Village selectedVillage,
            Tooltip tooltip
    ) {
        // Enable blending for UI
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // Render FPS and TPS counters
        renderPerformanceMetrics(fps, tps);

        // Render date and time
        renderCalendar(calendar);

        // Draw tooltip if present
        if (tooltip != null) {
            renderTooltip(tooltip);
        }
    }

    private void renderPerformanceMetrics(double fps, double tps) {
        float textScale = 0.5f;
        float rightMargin = 10.0f;

        // Format the strings
        String fpsText = String.format("FPS: %.1f", fps);
        String tpsText = String.format("TPS: %.1f", tps);

        // Position the text in the top-right corner
        float fpsX = windowWidth - rightMargin - 100.0f;
        float tpsX = windowWidth - rightMargin - 100.0f;
        float fpsY = 20.0f;
        float tpsY = 40.0f;

        // Render the text
        textRenderer.renderText(fpsText, fpsX, fpsY, textScale, LIGHT_GRAY);
        textRenderer.renderText(tpsText, tpsX, tpsY, textScale, LIGHT_GRAY);
    }

    private void renderCalendar(CalendarSystem calendar) {
        if (calendar == null) return;

        float textScale = 0.5f;
        float leftMargin = 10.0f;

        // Get calendar information
        String dateStr = calendar.getDateString();
        String timeStr = calendar.getTimeString();
        String seasonStr = calendar.getSeason();

        // Format the strings
        String dateText = "Date: " + dateStr;
        String timeText = "Time: " + timeStr;
        String seasonText = "Season: " + seasonStr;

        // Position the text in the top-left corner
        float x = leftMargin;
        float dateY = 20.0f;
        float timeY = 40.0f;
        float seasonY = 60.0f;

        // Render the text
        textRenderer.renderText(dateText, x, dateY, textScale, LIGHT_GRAY);
        textRenderer.renderText(timeText, x, timeY, textScale, LIGHT_GRAY);
        textRenderer.renderText(seasonText, x, seasonY, textScale, LIGHT_GRAY);
    }

    private void renderTooltip(Tooltip tt) {
        float tx = tt.getX(), ty = tt.getY();

        // Ensure tooltip stays within window bounds
        if (tx + 300 > windowWidth) tx = windowWidth - 300;
        if (ty + (tt.getLines().size() * 20) > windowHeight) ty = windowHeight - (tt.getLines().size() * 20);

        // Render tooltip background
        float padding = 5.0f;
        float tooltipWidth = 0;
        float lineHeight = 20.0f;

        // Calculate the tooltip width based on the longest line
        for (String line : tt.getLines()) {
            float lineWidth = line.length() * 8.0f; // Approximation
            tooltipWidth = Math.max(tooltipWidth, lineWidth);
        }

        // Add padding to tooltip width
        tooltipWidth += padding * 2;

        // Calculate the tooltip height
        float tooltipHeight = tt.getLines().size() * lineHeight + padding * 2;

        // Render the background
        Vector4f bgColor = new Vector4f(0.0f, 0.0f, 0.0f, 0.8f);
        RenderUtils.renderRectangle(tx - padding, ty - padding,
                tooltipWidth, tooltipHeight,
                bgColor, projectionMatrix);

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

    // This is not the complete UIRenderer.java file - just the new methods to add

    /**
     * Gets the text renderer instance.
     *
     * @return the text renderer
     */
    public TextRenderer getTextRenderer() {
        return textRenderer;
    }

    /**
     * Gets the projection matrix for UI rendering.
     *
     * @return the projection matrix
     */
    public Matrix4f getProjectionMatrix() {
        return projectionMatrix;
    }

    public void cleanup() {
        if (textRenderer != null) {
            textRenderer.cleanup();
        }
    }
}