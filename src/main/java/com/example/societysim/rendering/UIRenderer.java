package com.example.societysim.rendering;

import com.example.societysim.CalendarSystem;
import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.entity.Villager;
import com.example.societysim.job.Job;
import com.example.societysim.Tooltip;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import static org.lwjgl.opengl.GL11.*;

/**
 * Renders UI elements including panels, tooltips, and text.
 * Uses the new batched TextRenderer.
 */
public class UIRenderer {
    // Batched text renderer
    private TextRenderer textRenderer;

    // UI layout constants
    private static final float PANEL_PADDING      = 10f;
    private static final float TEXT_LEFT_MARGIN   = 15f;
    private static final float TEXT_LINE_HEIGHT   = 20f;
    private static final float TEXT_SCALE         = 0.5f;

    // Window dimensions
    private int windowWidth;
    private int windowHeight;

    // Projection matrix
    private Matrix4f projectionMatrix;

    public UIRenderer(int windowWidth, int windowHeight) {
        this.windowWidth  = windowWidth;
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
        this.windowWidth  = width;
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

        // Determine and draw the info panel background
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

        // Draw the fixed info panel (FPS/TPS/Date/Season)
        renderInfoPanel(10, 10, calendar, fps, tps, selectedBuilding);

        // Draw tooltip background if present
        if (tooltip != null) {
            renderTooltip(tooltip);
        }

        // Draw all UI text in one batch per string
        renderTextElements(calendar, fps, tps, selectedVillager, selectedBuilding, selectedVillage, tooltip, panelDims);
    }

    private static class PanelDimensions {
        float width  = 0;
        float height = 0;
        PanelDimensions() {}
        PanelDimensions(float w, float h) { width = w; height = h; }
    }

    private PanelDimensions calculateVillagerPanelDimensions(Villager v) {
        int lines = 3; // header + basic
        Job job = v.getCurrentJob();
        lines += (job != null) ? 5 : 1;
        lines += (v.getTask() != null) ? 2 : 1;
        lines += 5; // stats
        lines += 1 + v.getInventory().getStacks().size(); // inventory header + items
        float h = lines * TEXT_LINE_HEIGHT + 2 * PANEL_PADDING;
        return new PanelDimensions(280, h);
    }

    private PanelDimensions calculateBuildingPanelDimensions(Building b) {
        int lines = 2;
        if (b instanceof Farm) {
            Farm f = (Farm)b;
            lines += 1;
            if      (f.hasProduceReady()) lines += 3;
            else if (f.isGrowing())       lines += 3;
            else if (f.canPlant())        lines += 2;
            lines += 2;
        } else {
            lines += 2;
        }
        float h = lines * TEXT_LINE_HEIGHT + 2 * PANEL_PADDING;
        return new PanelDimensions(230, h);
    }

    private PanelDimensions calculateVillagePanelDimensions(Village v) {
        int lines = 3 + 1 + 2; // name/pop/buildings + stats header + two job types
        float h = lines * TEXT_LINE_HEIGHT + 2 * PANEL_PADDING;
        return new PanelDimensions(200, h);
    }

    private void renderVillagerPanel(float x, float y, Villager v, PanelDimensions d) {
        Vector4f bg = new Vector4f(0.133f,0.133f,0.133f,0.8f);
        RenderUtils.renderRectangle(x, y, d.width, d.height, bg, projectionMatrix);
    }

    private void renderBuildingPanel(float x, float y, Building b, PanelDimensions d) {
        Vector4f bg = new Vector4f(0.133f,0.133f,0.133f,0.8f);
        RenderUtils.renderRectangle(x, y, d.width, d.height, bg, projectionMatrix);
        if (b instanceof Farm) {
            Farm f = (Farm)b;
            if (f.isGrowing()) {
                float barY = y + PANEL_PADDING + 5 * TEXT_LINE_HEIGHT;
                Vector4f bgCol = new Vector4f(0.5f,0.5f,0.5f,0.8f);
                RenderUtils.renderRectangle(x + PANEL_PADDING, barY, d.width - 2*PANEL_PADDING, 10, bgCol, projectionMatrix);
                Vector4f fgCol = new Vector4f(0.0f,0.8f,0.0f,0.8f);
                float prog = (float)f.getGrowthFraction();
                RenderUtils.renderRectangle(x + PANEL_PADDING, barY, (d.width-2*PANEL_PADDING)*prog, 10, fgCol, projectionMatrix);
            }
        }
    }

    private void renderVillagePanel(float x, float y, Village v, PanelDimensions d) {
        Vector4f bg = new Vector4f(0.133f,0.133f,0.133f,0.8f);
        RenderUtils.renderRectangle(x, y, d.width, d.height, bg, projectionMatrix);
    }

    private void renderInfoPanel(float x, float y, CalendarSystem cs,
                                 double fps, double tps, Building sb) {
        Vector4f bg = new Vector4f(0.133f,0.133f,0.133f,0.6f);
        float h = 80 + ((sb instanceof Farm) ? 20 : 0);
        RenderUtils.renderRectangle(x, y, 300, h, bg, projectionMatrix);
    }

    private void renderTooltip(Tooltip tt) {
        float w = tt.getWidth(), h = tt.getHeight();
        float tx = tt.getX(), ty = tt.getY();
        if (tx + w > windowWidth) tx = windowWidth - w;
        if (ty + h > windowHeight) ty = windowHeight - h;
        Vector4f bg = new Vector4f(0,0,0,0.8f);
        RenderUtils.renderRectangle(tx, ty, w, h, bg, projectionMatrix);
    }

    private void renderTextElements(
            CalendarSystem calendar,
            double fps,
            double tps,
            Villager sv,
            Building sb,
            Village sV,
            Tooltip tt,
            PanelDimensions pd
    ) {
        Vector4f white     = new Vector4f(1,1,1,1);
        Vector4f lightGray = new Vector4f(0.8f,0.8f,0.8f,1);
        Vector4f lightGreen= new Vector4f(0.5f,1,0.5f,1);

        // Static info
        textRenderer.renderText(String.format("FPS: %.1f", fps),               20,  20, TEXT_SCALE, white);
        textRenderer.renderText(String.format("TPS: %.1f", tps),               20,  40, TEXT_SCALE, white);
        textRenderer.renderText(calendar.getDateString()+ " "+calendar.getTimeString(), 20, 60, TEXT_SCALE, white);
        textRenderer.renderText("Season: "+calendar.getSeason(),               20,  80, TEXT_SCALE, white);

        // Villager panel text
        if (sv != null) {
            float x = 10 + TEXT_LEFT_MARGIN;
            float y = 120 + PANEL_PADDING;
            // Title
            textRenderer.renderText("Villager Details", x, y, TEXT_SCALE * 1.2f, lightGreen);
            y += TEXT_LINE_HEIGHT;

            Job job = sv.getCurrentJob();
            if (job != null) {
                textRenderer.renderText("Job: " + job.getTitle(), x, y, TEXT_SCALE, white);
                y += TEXT_LINE_HEIGHT;
                // description (wrapped simply)
                String desc = job.getDescription();
                if (desc.length() > 40) {
                    int sp = desc.lastIndexOf(' ', 40);
                    if (sp > 0) {
                        textRenderer.renderText(desc.substring(0, sp),     x, y, TEXT_SCALE, lightGray);
                        y += TEXT_LINE_HEIGHT;
                        textRenderer.renderText(desc.substring(sp + 1),    x, y, TEXT_SCALE, lightGray);
                        y += TEXT_LINE_HEIGHT;
                    } else {
                        textRenderer.renderText(desc, x, y, TEXT_SCALE, lightGray);
                        y += TEXT_LINE_HEIGHT;
                    }
                } else {
                    textRenderer.renderText(desc, x, y, TEXT_SCALE, lightGray);
                    y += TEXT_LINE_HEIGHT;
                }
                textRenderer.renderText("Level: " + job.getLevel(),      x, y, TEXT_SCALE, white);
                y += TEXT_LINE_HEIGHT;
                int exp       = job.getExperience();
                int expNext   = job.getLevel() * 100;
                int expLast   = (job.getLevel()-1)*100;
                String prog   = String.format("Exp: %d/%d", exp-expLast, expNext-expLast);
                textRenderer.renderText(prog, x, y, TEXT_SCALE, white);
                y += TEXT_LINE_HEIGHT;
                textRenderer.renderText("Tasks Done: " + job.getTasksCompleted(), x, y, TEXT_SCALE, white);
                y += TEXT_LINE_HEIGHT;
            } else {
                textRenderer.renderText("Job: Unemployed", x, y, TEXT_SCALE, white);
                y += TEXT_LINE_HEIGHT;
            }

            if (sv.getTask() != null) {
                textRenderer.renderText("Current Task:", x, y, TEXT_SCALE, lightGreen);
                y += TEXT_LINE_HEIGHT;
                textRenderer.renderText(sv.getTask().getName(), x, y, TEXT_SCALE, white);
                y += TEXT_LINE_HEIGHT;
                float p = (float) sv.getTask().getProgressFraction()*100f;
                textRenderer.renderText(String.format("Progress: %.1f%%", p), x, y, TEXT_SCALE, white);
                y += TEXT_LINE_HEIGHT;
            } else {
                textRenderer.renderText("No active task", x, y, TEXT_SCALE, lightGray);
                y += TEXT_LINE_HEIGHT;
            }

            // stats
            textRenderer.renderText("Statistics:", x, y, TEXT_SCALE, lightGreen);
            y += TEXT_LINE_HEIGHT;
            textRenderer.renderText(String.format("Age: %.1f yrs", sv.getAgeYears()), x, y, TEXT_SCALE, white);
            // ... add more stats if desired
        }

        // Render tooltip text if available
        if (tt != null) {
            for (int i = 0; i < tt.getLines().size(); i++) {
                textRenderer.renderText(
                        tt.getLines().get(i),
                        tt.getX() + 5,
                        tt.getY() + 5 + i * TEXT_LINE_HEIGHT,
                        TEXT_SCALE,
                        i == 0 ? new Vector4f(1.0f, 0.843f, 0.0f, 1.0f) : white
                );
            }
        }
    }

    public void cleanup() {
        if (textRenderer != null) {
            textRenderer.cleanup();
        }
    }
}