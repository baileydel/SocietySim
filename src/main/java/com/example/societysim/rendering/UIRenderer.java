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
import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Renders UI elements including panels, tooltips, and text.
 */
public class UIRenderer {
    // Shaders
    private ShaderProgram uiShader;
    private ShaderProgram textShader;

    // Text rendering
    private TextRenderer textRenderer;

    // Buffers and vertex arrays for UI panels
    private int vaoId;
    private int vboId;
    private int eboId;

    // Constants for rendering
    private static final int VERTEX_SIZE = 9; // x, y, z, u, v, r, g, b, a
    private static final int MAX_UI_ELEMENTS = 50;
    private static final int VERTICES_PER_ELEMENT = 4; // quad vertices
    private static final int INDICES_PER_ELEMENT = 6; // 2 triangles

    // Buffer for UI vertices
    private FloatBuffer vertexBuffer;

    // Window dimensions
    private int windowWidth;
    private int windowHeight;

    /**
     * Creates a new UI renderer.
     *
     * @param windowWidth the window width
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
            // Create shaders
            uiShader = createUIShader();
            textShader = createTextShader();

            // Initialize text renderer
            textRenderer = new TextRenderer();

            // Create vertex array object for UI panels
            vaoId = glGenVertexArrays();
            glBindVertexArray(vaoId);

            // Create vertex buffer object
            vboId = glGenBuffers();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);

            // Allocate buffer for maximum number of UI elements
            glBufferData(GL_ARRAY_BUFFER,
                    MAX_UI_ELEMENTS * VERTICES_PER_ELEMENT * VERTEX_SIZE * Float.BYTES,
                    GL_DYNAMIC_DRAW);

            // Position attribute
            glVertexAttribPointer(0, 3, GL_FLOAT, false, VERTEX_SIZE * Float.BYTES, 0);
            glEnableVertexAttribArray(0);

            // Texture coordinates attribute
            glVertexAttribPointer(1, 2, GL_FLOAT, false, VERTEX_SIZE * Float.BYTES, 3 * Float.BYTES);
            glEnableVertexAttribArray(1);

            // Color attribute
            glVertexAttribPointer(2, 4, GL_FLOAT, false, VERTEX_SIZE * Float.BYTES, 5 * Float.BYTES);
            glEnableVertexAttribArray(2);

            // Create element buffer object for indices
            eboId = glGenBuffers();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboId);

            // Setup indices for quads
            int[] indices = new int[MAX_UI_ELEMENTS * INDICES_PER_ELEMENT];
            for (int i = 0; i < MAX_UI_ELEMENTS; i++) {
                // First triangle
                indices[i * 6 + 0] = i * 4 + 0;
                indices[i * 6 + 1] = i * 4 + 1;
                indices[i * 6 + 2] = i * 4 + 2;

                // Second triangle
                indices[i * 6 + 3] = i * 4 + 0;
                indices[i * 6 + 4] = i * 4 + 2;
                indices[i * 6 + 5] = i * 4 + 3;
            }

            glBufferData(GL_ELEMENT_ARRAY_BUFFER, indices, GL_STATIC_DRAW);

            // Unbind VAO
            glBindVertexArray(0);

            // Create direct buffer using BufferUtils (important for OpenGL!)
            vertexBuffer = BufferUtils.createFloatBuffer(MAX_UI_ELEMENTS * VERTICES_PER_ELEMENT * VERTEX_SIZE);

        } catch (Exception e) {
            System.err.println("Error initializing UIRenderer: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Creates a UI shader for rendering UI elements.
     *
     * @return the shader program
     * @throws Exception if shader creation fails
     */
    private ShaderProgram createUIShader() throws Exception {
        String vertexShaderSource =
                "#version 330 core\n" +
                        "layout (location = 0) in vec3 position;\n" +
                        "layout (location = 1) in vec2 texCoord;\n" +
                        "layout (location = 2) in vec4 color;\n" +
                        "\n" +
                        "out vec2 fragTexCoord;\n" +
                        "out vec4 fragColor;\n" +
                        "\n" +
                        "uniform mat4 projectionMatrix;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    gl_Position = projectionMatrix * vec4(position, 1.0);\n" +
                        "    fragTexCoord = texCoord;\n" +
                        "    fragColor = color;\n" +
                        "}\n";

        String fragmentShaderSource =
                "#version 330 core\n" +
                        "in vec2 fragTexCoord;\n" +
                        "in vec4 fragColor;\n" +
                        "\n" +
                        "out vec4 outColor;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    outColor = fragColor;\n" +
                        "}\n";

        return new ShaderProgram(vertexShaderSource, fragmentShaderSource);
    }

    /**
     * Creates a text shader for rendering text.
     *
     * @return the shader program
     * @throws Exception if shader creation fails
     */
    private ShaderProgram createTextShader() throws Exception {
        String vertexShaderSource =
                "#version 330 core\n" +
                        "layout (location = 0) in vec3 position;\n" +
                        "layout (location = 1) in vec2 texCoord;\n" +
                        "\n" +
                        "out vec2 fragTexCoord;\n" +
                        "\n" +
                        "uniform mat4 projectionMatrix;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    gl_Position = projectionMatrix * vec4(position, 1.0);\n" +
                        "    fragTexCoord = texCoord;\n" +
                        "}\n";

        String fragmentShaderSource =
                "#version 330 core\n" +
                        "in vec2 fragTexCoord;\n" +
                        "\n" +
                        "out vec4 outColor;\n" +
                        "\n" +
                        "uniform sampler2D fontTexture;\n" +
                        "uniform vec4 textColor;\n" +
                        "uniform float smoothing;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    float distance = texture(fontTexture, fragTexCoord).r;\n" +
                        "    float alpha = smoothstep(0.5 - smoothing, 0.5 + smoothing, distance);\n" +
                        "    outColor = vec4(textColor.rgb, textColor.a * alpha);\n" +
                        "}\n";

        return new ShaderProgram(vertexShaderSource, fragmentShaderSource);
    }

    /**
     * Updates the window dimensions.
     *
     * @param width the new window width
     * @param height the new window height
     */
    public void updateWindowSize(int width, int height) {
        this.windowWidth = width;
        this.windowHeight = height;
    }

    /**
     * Renders all UI elements.
     *
     * @param calendar the calendar system for time display
     * @param fps the current FPS
     * @param tps the current ticks per second
     * @param selectedVillager the currently selected villager or null
     * @param selectedBuilding the currently selected building or null
     * @param selectedVillage the currently selected village or null
     * @param tooltip the current tooltip to display or null
     */
    public void render(
            CalendarSystem calendar,
            double fps,
            double tps,
            Villager selectedVillager,
            Building selectedBuilding,
            Village selectedVillage,
            Tooltip tooltip) {

        // Reset vertex buffer
        vertexBuffer.clear();
        int elementCount = 0;

        // Create orthographic projection for UI
        Matrix4f projectionMatrix = new Matrix4f().ortho(
                0, windowWidth,           // left, right
                windowHeight, 0,           // bottom, top (flipped for screen coordinates)
                -1.0f, 1.0f                // near, far
        );

        // Render info panels
        if (selectedVillager != null) {
            elementCount += renderVillagerPanel(10, 120, selectedVillager);
        } else if (selectedBuilding != null) {
            elementCount += renderBuildingPanel(10, 120, selectedBuilding);
        } else if (selectedVillage != null) {
            elementCount += renderVillagePanel(10, 120, selectedVillage);
        }

        // Render FPS, TPS, and time info
        elementCount += renderInfoPanel(10, 10, calendar, fps, tps, selectedBuilding);

        // Render tooltip if available
        if (tooltip != null) {
            elementCount += renderTooltip(tooltip);
        }

        // Only proceed if we have UI elements to render
        if (elementCount > 0) {
            // Prepare buffer for reading
            vertexBuffer.flip();

            // Bind shader and set uniforms
            uiShader.bind();
            uiShader.setUniform("projectionMatrix", projectionMatrix);

            // Bind VAO
            glBindVertexArray(vaoId);

            // Update vertex data for all UI elements
            glBindBuffer(GL_ARRAY_BUFFER, vboId);

            // Upload data to GPU - use the properly sized buffer
            glBufferSubData(GL_ARRAY_BUFFER, 0, vertexBuffer);

            // Draw UI elements
            glDrawElements(GL_TRIANGLES, elementCount * INDICES_PER_ELEMENT, GL_UNSIGNED_INT, 0);

            // Unbind VAO and shader
            glBindVertexArray(0);
            uiShader.unbind();
        }

        // Render text for info panels, tooltips, etc.
        renderText(calendar, fps, tps, selectedVillager, selectedBuilding, selectedVillage, tooltip);
    }

    /**
     * Adds a quad (rectangle) to the vertex buffer.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     * @param color the color (RGBA)
     * @return 1 (elements added)
     */
    private int addQuad(float x, float y, float width, float height, Vector4f color) {
        // Check if we have enough room in the buffer
        if (vertexBuffer.remaining() < VERTICES_PER_ELEMENT * VERTEX_SIZE) {
            System.err.println("Warning: UI vertex buffer is full - skipping element");
            return 0;
        }

        // Top-left
        vertexBuffer.put(x).put(y).put(0f);               // Position
        vertexBuffer.put(0f).put(0f);                     // Texture coordinates
        vertexBuffer.put(color.x).put(color.y).put(color.z).put(color.w); // Color

        // Top-right
        vertexBuffer.put(x + width).put(y).put(0f);
        vertexBuffer.put(1f).put(0f);
        vertexBuffer.put(color.x).put(color.y).put(color.z).put(color.w);

        // Bottom-right
        vertexBuffer.put(x + width).put(y + height).put(0f);
        vertexBuffer.put(1f).put(1f);
        vertexBuffer.put(color.x).put(color.y).put(color.z).put(color.w);

        // Bottom-left
        vertexBuffer.put(x).put(y + height).put(0f);
        vertexBuffer.put(0f).put(1f);
        vertexBuffer.put(color.x).put(color.y).put(color.z).put(color.w);

        return 1; // One quad added
    }

    /**
     * Renders a panel showing information about the selected villager.
     *
     * @param x the x-coordinate of the panel
     * @param y the y-coordinate of the panel
     * @param villager the villager to display information for
     * @return the number of UI elements added
     */
    private int renderVillagerPanel(float x, float y, Villager villager) {
        // Background panel - semi-transparent dark gray
        Vector4f panelColor = new Vector4f(0.133f, 0.133f, 0.133f, 0.8f);
        return addQuad(x, y, 280, 300, panelColor);
    }

    /**
     * Renders a panel showing information about the selected building.
     *
     * @param x the x-coordinate of the panel
     * @param y the y-coordinate of the panel
     * @param building the building to display information for
     * @return the number of UI elements added
     */
    private int renderBuildingPanel(float x, float y, Building building) {
        // Background panel - semi-transparent dark gray
        Vector4f panelColor = new Vector4f(0.133f, 0.133f, 0.133f, 0.8f);
        int elements = 0;

        // Building info panel
        elements += addQuad(x, y, 220, 180, panelColor);

        // If it's a farm, add progress bars
        if (building instanceof Farm) {
            Farm farm = (Farm) building;
            if (farm.isGrowing()) {
                // Growth progress bar background (gray)
                Vector4f barBgColor = new Vector4f(0.5f, 0.5f, 0.5f, 0.8f);
                elements += addQuad(x + 10, y + 100, 200, 10, barBgColor);

                // Growth progress bar fill (green)
                Vector4f barFillColor = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f);
                float progress = (float) farm.getGrowthFraction();
                elements += addQuad(x + 10, y + 100, 200 * progress, 10, barFillColor);
            }
        }

        return elements;
    }

    /**
     * Renders a panel showing information about the selected village.
     *
     * @param x the x-coordinate of the panel
     * @param y the y-coordinate of the panel
     * @param village the village to display information for
     * @return the number of UI elements added
     */
    private int renderVillagePanel(float x, float y, Village village) {
        // Background panel - semi-transparent dark gray
        Vector4f panelColor = new Vector4f(0.133f, 0.133f, 0.133f, 0.8f);
        return addQuad(x, y, 200, 160, panelColor);
    }

    /**
     * Renders the basic info panel (FPS, TPS, time).
     *
     * @param x the x-coordinate of the panel
     * @param y the y-coordinate of the panel
     * @param calendar the calendar system for time information
     * @param fps the current FPS
     * @param tps the current TPS
     * @param selectedBuilding the currently selected building
     * @return the number of UI elements added
     */
    private int renderInfoPanel(float x, float y, CalendarSystem calendar,
                                double fps, double tps, Building selectedBuilding) {
        // Background panel - semi-transparent dark gray
        Vector4f panelColor = new Vector4f(0.133f, 0.133f, 0.133f, 0.6f);

        // Calculate panel height based on content
        float panelHeight = 80; // Base height for FPS, TPS, date, season

        // Add height for farm mode if needed
        if (selectedBuilding instanceof Farm) {
            panelHeight += 20;
        }

        return addQuad(x, y, 300, panelHeight, panelColor);
    }

    /**
     * Renders a tooltip.
     *
     * @param tooltip the tooltip to render
     * @return the number of UI elements added
     */
    private int renderTooltip(Tooltip tooltip) {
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

        return addQuad(tooltipX, tooltipY, tooltipWidth, tooltipHeight, tooltipColor);
    }

    /**
     * Renders text for all UI elements.
     *
     * @param calendar the calendar system for time display
     * @param fps the current FPS
     * @param tps the current ticks per second
     * @param selectedVillager the currently selected villager or null
     * @param selectedBuilding the currently selected building or null
     * @param selectedVillage the currently selected village or null
     * @param tooltip the current tooltip to display or null
     */
    private void renderText(
            CalendarSystem calendar,
            double fps,
            double tps,
            Villager selectedVillager,
            Building selectedBuilding,
            Village selectedVillage,
            Tooltip tooltip) {

        // Skip if text renderer isn't initialized
        if (textRenderer == null) return;

        // Create projection matrix for text
        Matrix4f projectionMatrix = new Matrix4f().ortho(
                0, windowWidth,           // left, right
                windowHeight, 0,           // bottom, top (flipped for screen coordinates)
                -1.0f, 1.0f                // near, far
        );

        // Set up text shader
        ShaderProgram shader = textRenderer.getShader();
        if (shader != null) {
            shader.bind();
            shader.setUniform("projectionMatrix", projectionMatrix);
        }

        // Render FPS, TPS, and calendar information
        textRenderer.renderText(String.format("FPS: %.1f", fps), 20, 20, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        textRenderer.renderText(String.format("TPS: %.1f", tps), 20, 40, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        textRenderer.renderText(calendar.getDateString() + " " + calendar.getTimeString(), 20, 60, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        textRenderer.renderText("Season: " + calendar.getSeason(), 20, 80, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));

        // Render villager panel text
        if (selectedVillager != null) {
            renderVillagerPanelText(20, 130, selectedVillager);
        }
        // Render building panel text
        else if (selectedBuilding != null) {
            renderBuildingPanelText(20, 130, selectedBuilding);
        }
        // Render village panel text
        else if (selectedVillage != null) {
            renderVillagePanelText(20, 130, selectedVillage);
        }

        // Render tooltip text
        if (tooltip != null) {
            renderTooltipText(tooltip);
        }

        // Unbind text shader
        if (shader != null) {
            shader.unbind();
        }
    }

    /**
     * Renders text for the villager information panel.
     *
     * @param x the x-coordinate of the text
     * @param y the y-coordinate of the text
     * @param villager the villager to display information for
     */
    private void renderVillagerPanelText(float x, float y, Villager villager) {
        // Title
        textRenderer.renderText("Villager Details:", x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;

        // Job information
        Job job = villager.getCurrentJob();
        if (job != null) {
            textRenderer.renderText("Job: " + job.getTitle(), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
            y += 20;
            textRenderer.renderText(job.getDescription(), x, y, 0.8f, new Vector4f(0.9f, 0.9f, 0.9f, 1.0f));
            y += 20;
            textRenderer.renderText("Level: " + job.getLevel(), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
            y += 20;
            textRenderer.renderText("Experience: " + job.getExperience() + "/100", x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
            y += 20;
            textRenderer.renderText("Tasks Completed: " + job.getTasksCompleted(), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
            y += 20;
        } else {
            textRenderer.renderText("Job: Unemployed", x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
            y += 20;
        }

        // Current task
        if (villager.getTask() != null) {
            textRenderer.renderText("Task: " + villager.getTask().getName(), x, y, 1.0f, new Vector4f(0.5f, 1.0f, 0.5f, 1.0f));
            y += 20;
            textRenderer.renderText(String.format("Progress: %.1f%%", villager.getTask().getProgressFraction() * 100), x, y, 1.0f, new Vector4f(0.5f, 1.0f, 0.5f, 1.0f));
            y += 20;
        } else {
            textRenderer.renderText("No active task", x, y, 1.0f, new Vector4f(1.0f, 1.0f, 0.5f, 1.0f));
            y += 20;
        }

        // Stats
        textRenderer.renderText(String.format("Age: %.1f yrs", villager.getAgeYears()), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;
        textRenderer.renderText(String.format("Health: %.1f", villager.getHealth()), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;
        textRenderer.renderText(String.format("Hunger: %.1f", villager.getHunger()), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;
        textRenderer.renderText(String.format("Stamina: %.1f", villager.getStamina()), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;
        textRenderer.renderText(String.format("Happiness: %.1f", villager.getHappiness()), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;

        // Inventory
        textRenderer.renderText("Inventory:", x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;

        // List inventory items
        for (int i = 0; i < villager.getInventory().getStacks().size(); i++) {
            textRenderer.renderText(villager.getInventory().getStacks().get(i).toString(),
                    x, y, 0.9f, new Vector4f(0.9f, 0.9f, 0.9f, 1.0f));
            y += 20;
        }
    }

    /**
     * Renders text for the building information panel.
     *
     * @param x the x-coordinate of the text
     * @param y the y-coordinate of the text
     * @param building the building to display information for
     */
    private void renderBuildingPanelText(float x, float y, Building building) {
        // Building name
        textRenderer.renderText("Building: " + building.getName(), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;

        // Farm-specific information
        if (building instanceof Farm) {
            Farm farm = (Farm) building;

            textRenderer.renderText("Crop: " + farm.getCropType().getProduceItem().getDisplayName(), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
            y += 20;

            // Farm status with appropriate colors
            if (farm.hasProduceReady()) {
                textRenderer.renderText("Status: Ready to harvest!", x, y, 1.0f, new Vector4f(1.0f, 0.84f, 0.0f, 1.0f));
                y += 20;
                textRenderer.renderText("Produce: " + farm.getProduceStock(), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
                y += 20;
                int batches = (int)(farm.getProduceStock() / farm.getCropType().getProducePerBatch());
                textRenderer.renderText("Batches: " + batches, x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
                y += 20;
            } else if (farm.isGrowing()) {
                textRenderer.renderText("Status: Growing", x, y, 1.0f, new Vector4f(0.2f, 0.8f, 0.2f, 1.0f));
                y += 20;
                int planted = farm.getPlantedBatches();
                int prog = farm.getGrowProgress();
                int dur = farm.getCropType().getGrowDuration();
                textRenderer.renderText("Planted: " + planted + " batch" + (planted == 1 ? "" : "es"), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
                y += 20;
                textRenderer.renderText(String.format("Progress: %d / %d (%.1f%%)",
                        prog, dur, farm.getGrowthFraction() * 100), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
                y += 20;
            } else if (farm.canPlant()) {
                textRenderer.renderText("Status: Ready for planting", x, y, 1.0f, new Vector4f(0.53f, 0.81f, 0.98f, 1.0f));
                y += 20;
                textRenderer.renderText("Seeds needed: " + farm.getCropType().getSeedsPerBatch() + " per batch", x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
                y += 20;
            }

            // Yield information
            textRenderer.renderText("Yield: " + farm.getCropType().getProducePerBatch() + " produce + " +
                    farm.getCropType().getSeedReturnPerBatch() + " seeds", x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
            y += 20;

            // Controls info
            textRenderer.renderText("Left-click: Send farmers here", x, y, 0.9f, new Vector4f(0.75f, 0.75f, 0.75f, 1.0f));

        } else {
            textRenderer.renderText("Standard building", x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
            y += 20;
            textRenderer.renderText("Click to assign workers", x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        }
    }

    /**
     * Renders text for the village information panel.
     *
     * @param x the x-coordinate of the text
     * @param y the y-coordinate of the text
     * @param village the village to display information for
     */
    private void renderVillagePanelText(float x, float y, Village village) {
        textRenderer.renderText("Village: " + village.getName(), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;
        textRenderer.renderText("Population: " + village.getPopulation(), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;
        textRenderer.renderText("Buildings: " + village.getBuildings().size(), x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;

        // Job statistics
        textRenderer.renderText("Jobs:", x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
        y += 20;

        // For simplicity, we'll just show placeholder job stats
        // In a real implementation, we would need to get actual job counts from the village
        Map<String, Integer> jobCounts = new HashMap<>();
        jobCounts.put("Farmer", 2);
        jobCounts.put("Baker", 1);

        for (Map.Entry<String, Integer> entry : jobCounts.entrySet()) {
            String jobTitle = entry.getKey();
            int count = entry.getValue();

            if (count > 0) {
                textRenderer.renderText(jobTitle + ": " + count, x + 10, y, 0.9f, new Vector4f(0.9f, 0.9f, 0.9f, 1.0f));
                y += 20;
            }
        }
    }

    /**
     * Renders text for a tooltip.
     *
     * @param tooltip the tooltip to render
     */
    private void renderTooltipText(Tooltip tooltip) {
        if (tooltip.getLines().isEmpty()) return;

        float x = tooltip.getX() + 5; // Padding
        float y = tooltip.getY() + 15; // Padding + line height

        for (String line : tooltip.getLines()) {
            textRenderer.renderText(line, x, y, 1.0f, new Vector4f(1.0f, 1.0f, 1.0f, 1.0f));
            y += 20; // Line height + spacing
        }
    }

    /**
     * Cleans up OpenGL resources.
     */
    public void cleanup() {
        if (uiShader != null) {
            uiShader.cleanup();
        }

        if (textShader != null) {
            textShader.cleanup();
        }

        if (textRenderer != null) {
            textRenderer.cleanup();
        }

        // Delete buffers and VAO
        glDeleteBuffers(vboId);
        glDeleteBuffers(eboId);
        glDeleteVertexArrays(vaoId);
    }
}