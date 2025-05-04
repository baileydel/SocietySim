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

        // Draw tooltip if present
        if (tooltip != null) {
            renderTooltip(tooltip);
        }
    }

    private void renderTooltip(Tooltip tt) {
        float tx = tt.getX(), ty = tt.getY();

        // Ensure tooltip stays within window bounds
        if (tx + 300 > windowWidth) tx = windowWidth - 300;
        if (ty + (tt.getLines().size() * 20) > windowHeight) ty = windowHeight - (tt.getLines().size() * 20);

        // Render tooltip text only (no background panel)
        Vector4f white = new Vector4f(1,1,1,1);
        Vector4f gold = new Vector4f(1.0f, 0.843f, 0.0f, 1.0f);
        float textScale = 0.5f;
        float lineHeight = 20.0f;

        for (int i = 0; i < tt.getLines().size(); i++) {
            textRenderer.renderText(
                    tt.getLines().get(i),
                    tx,
                    ty + i * lineHeight,
                    textScale,
                    i == 0 ? gold : white
            );
        }
    }

    public void cleanup() {
        if (textRenderer != null) {
            textRenderer.cleanup();
        }
    }
}