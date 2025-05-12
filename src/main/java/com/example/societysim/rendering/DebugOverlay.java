package com.example.societysim.rendering;

import com.example.societysim.world.GameWorld;
import org.joml.Vector4f;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;

/**
 * Displays debug information as an overlay.
 * Shows rendering statistics, entity counts, and performance metrics.
 * Updated to include frustum culling statistics.
 */
public class DebugOverlay {
    // Spacing constants
    private static final float Y_START = 140.0f;
    private static final float LINE_HEIGHT = 18.0f;
    private static final float LEFT_MARGIN = 10.0f;
    private static final float COLUMN_WIDTH = 230.0f;

    // Text appearance
    private static final float TEXT_SCALE = 0.4f;
    private static final Vector4f HEADER_COLOR = new Vector4f(0.0f, 1.0f, 1.0f, 1.0f); // Cyan
    private static final Vector4f TEXT_COLOR = new Vector4f(0.8f, 0.8f, 0.8f, 1.0f);   // Light gray
    private static final Vector4f COUNT_COLOR = new Vector4f(1.0f, 1.0f, 0.5f, 1.0f);  // Light yellow
    private static final Vector4f CULLING_COLOR = new Vector4f(0.0f, 1.0f, 0.5f, 1.0f); // Light green

    // Performance tracking data
    private final Map<IRenderable.RenderableType, Integer> objectCounts = new ConcurrentHashMap<>();
    private int totalVertices = 0;
    private int totalDrawCalls = 0;
    private int totalTriangles = 0;
    private int culledObjects = 0;
    private int totalObjects = 0;

    // Reference to game data
    private final GameWorld gameWorld;

    // Show/hide configuration
    private boolean showDebugInfo = false;
    private boolean showRenderingDetails = false;
    private boolean showWorldStats = false;
    private boolean showCullingStats = true;

    public DebugOverlay(GameWorld gameWorld) {
        this.gameWorld = gameWorld;
        this.showDebugInfo = true; // Default to showing debug info
    }

    /**
     * Updates rendering statistics for the current frame.
     *
     * @param renderables list of all objects rendered this frame
     * @param drawCalls number of draw calls made
     */
    public void updateStatistics(List<IRenderable> renderables, int drawCalls) {
        if (!showDebugInfo) return;

        // Reset counters
        objectCounts.clear();
        totalVertices = 0;
        totalTriangles = 0;
        totalDrawCalls = drawCalls;

        // Count objects by type
        for (IRenderable obj : renderables) {
            IRenderable.RenderableType type = obj.getType();

            // Update count for this type
            objectCounts.put(type, objectCounts.getOrDefault(type, 0) + 1);

            // Count vertices and triangles if detailed stats are enabled
            if (showRenderingDetails) {
                float[] vertices = obj.getVertices();
                int[] indices = obj.getIndices();

                if (vertices != null) {
                    totalVertices += vertices.length / 3; // Each vertex has 3 floats (x,y,z)
                }

                if (indices != null) {
                    totalTriangles += indices.length / 3; // Each triangle has 3 indices
                }
            }
        }
    }

    /**
     * Updates frustum culling statistics.
     *
     * @param culledCount number of objects culled this frame
     * @param totalCount total number of objects processed
     */
    public void updateCullingStatistics(int culledCount, int totalCount) {
        this.culledObjects = culledCount;
        this.totalObjects = totalCount;
    }

    /**
     * Renders the debug overlay.
     *
     * @param textRenderer text renderer for drawing text
     * @param windowWidth window width for positioning
     * @param windowHeight window height for positioning
     * @param fps current frames per second
     * @param tps current ticks per second
     */
    public void render(TextRenderer textRenderer, int windowWidth, int windowHeight, double fps, double tps) {
        if (!showDebugInfo) return;

        float y = Y_START;

        // Column 1: Basic Performance Stats
        y = renderBasicStats(textRenderer, LEFT_MARGIN, y, fps, tps);

        // If culling stats are enabled, show them next
        if (showCullingStats) {
            y = renderCullingStats(textRenderer, LEFT_MARGIN, y + LINE_HEIGHT);
        }

        // Column 2: Object Counts
        y = Y_START;
        y = renderObjectCounts(textRenderer, LEFT_MARGIN, y + LINE_HEIGHT + 150);

        // Optional detailed rendering stats
        if (showRenderingDetails) {
            y = renderDetailedRenderingStats(textRenderer, LEFT_MARGIN, y + LINE_HEIGHT );
        }

        // Optional world statistics
        if (showWorldStats) {
            y = renderWorldStats(textRenderer, LEFT_MARGIN, y + LINE_HEIGHT * 2);
        }
    }

    /**
     * Renders basic performance statistics.
     */
    private float renderBasicStats(TextRenderer textRenderer, float x, float y, double fps, double tps) {
        textRenderer.renderText("PERFORMANCE", x, y, TEXT_SCALE, HEADER_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("FPS: %.1f", fps), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("TPS: %.1f", tps), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("Draw Calls: %d", totalDrawCalls), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        return y;
    }

    /**
     * Renders frustum culling statistics.
     */
    private float renderCullingStats(TextRenderer textRenderer, float x, float y) {
        textRenderer.renderText("FRUSTUM CULLING", x, y, TEXT_SCALE, HEADER_COLOR);
        y += LINE_HEIGHT;

        int visibleObjects = totalObjects - culledObjects;
        float cullingPercentage = totalObjects > 0 ? (culledObjects * 100.0f / totalObjects) : 0;

        textRenderer.renderText(String.format("Total Objects: %d", totalObjects), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("Visible Objects: %d", visibleObjects), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("Culled Objects: %d (%.1f%%)", culledObjects, cullingPercentage),
                x, y, TEXT_SCALE, CULLING_COLOR);
        y += LINE_HEIGHT;

        return y;
    }

    /**
     * Renders object counts by type.
     */
    private float renderObjectCounts(TextRenderer textRenderer, float x, float y) {
        textRenderer.renderText("OBJECT COUNTS", x, y, TEXT_SCALE, HEADER_COLOR);
        y += LINE_HEIGHT;

        int totalObjects = objectCounts.values().stream().mapToInt(Integer::intValue).sum();
        textRenderer.renderText(String.format("Rendered Objects: %d", totalObjects), x, y, TEXT_SCALE, COUNT_COLOR);
        y += LINE_HEIGHT;

        // Render counts for each type
        for (IRenderable.RenderableType type : IRenderable.RenderableType.values()) {
            int count = objectCounts.getOrDefault(type, 0);
            if (count > 0) {
                textRenderer.renderText(
                        String.format("%s: %d", formatTypeName(type), count),
                        x, y, TEXT_SCALE, TEXT_COLOR
                );
                y += LINE_HEIGHT;
            }
        }

        return y;
    }

    /**
     * Renders detailed rendering statistics.
     */
    private float renderDetailedRenderingStats(TextRenderer textRenderer, float x, float y) {
        textRenderer.renderText("RENDERING DETAILS", x, y, TEXT_SCALE, HEADER_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("Total Vertices: %d", totalVertices), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("Total Triangles: %d", totalTriangles), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        // Memory usage
        long usedMemory = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1024 / 1024;
        long totalMemory = Runtime.getRuntime().totalMemory() / 1024 / 1024;
        textRenderer.renderText(String.format("Memory: %d MB / %d MB", usedMemory, totalMemory), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        return y;
    }

    /**
     * Renders world statistics.
     */
    private float renderWorldStats(TextRenderer textRenderer, float x, float y) {
        if (gameWorld == null) return y;

        textRenderer.renderText("WORLD STATISTICS", x, y, TEXT_SCALE, HEADER_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("Villages: %d", gameWorld.getVillages().size()), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("Villagers: %d", gameWorld.getVillagers().size()), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("Trees: %d", gameWorld.getTrees().size()), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("Stones: %d", gameWorld.getStones().size()), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        textRenderer.renderText(String.format("Buildings: %d", gameWorld.getAllBuildings().size()), x, y, TEXT_SCALE, TEXT_COLOR);
        y += LINE_HEIGHT;

        return y;
    }

    /**
     * Formats type names for display.
     */
    private String formatTypeName(IRenderable.RenderableType type) {
        String name = type.name();
        return name.charAt(0) + name.substring(1).toLowerCase().replace("_", " ");
    }

    /**
     * Toggles the debug overlay on/off.
     *
     * @return the new state
     */
    public boolean toggleDebugInfo() {
        showDebugInfo = !showDebugInfo;
        return showDebugInfo;
    }

    /**
     * Toggles detailed rendering statistics display.
     *
     * @return the new state
     */
    public boolean toggleRenderingDetails() {
        showRenderingDetails = !showRenderingDetails;
        return showRenderingDetails;
    }

    /**
     * Toggles world statistics display.
     *
     * @return the new state
     */
    public boolean toggleWorldStats() {
        showWorldStats = !showWorldStats;
        return showWorldStats;
    }

    /**
     * Toggles culling statistics display.
     *
     * @return the new state
     */
    public boolean toggleCullingStats() {
        showCullingStats = !showCullingStats;
        return showCullingStats;
    }

    /**
     * Gets whether debug info is currently displayed.
     *
     * @return true if debug info is showing
     */
    public boolean isShowingDebugInfo() {
        return showDebugInfo;
    }

    /**
     * Gets whether detailed rendering stats are shown.
     *
     * @return true if detailed rendering stats are showing
     */
    public boolean isShowingRenderingDetails() {
        return showRenderingDetails;
    }

    /**
     * Gets whether world stats are shown.
     *
     * @return true if world stats are showing
     */
    public boolean isShowingWorldStats() {
        return showWorldStats;
    }

    /**
     * Gets whether culling stats are shown.
     *
     * @return true if culling stats are showing
     */
    public boolean isShowingCullingStats() {
        return showCullingStats;
    }
}