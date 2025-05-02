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
 * Improved text positioning and alignment.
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

    // Constants for UI layout
    private static final float PANEL_PADDING = 10f;
    private static final float TEXT_LEFT_MARGIN = 15f;
    private static final float TEXT_LINE_HEIGHT = 20f;
    private static final float TEXT_SCALE = 0.5f;

    // Buffer for UI vertices
    private FloatBuffer vertexBuffer;

    // Window dimensions
    private int windowWidth;
    private int windowHeight;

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
     * @param width  the new window width
     * @param height the new window height
     */
    public void updateWindowSize(int width, int height) {
        this.windowWidth = width;
        this.windowHeight = height;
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
        PanelDimensions panelDims = new PanelDimensions();

        if (selectedVillager != null) {
            panelDims = calculateVillagerPanelDimensions(selectedVillager);
            elementCount += renderVillagerPanel(10, 120, selectedVillager, panelDims);
        } else if (selectedBuilding != null) {
            panelDims = calculateBuildingPanelDimensions(selectedBuilding);
            elementCount += renderBuildingPanel(10, 120, selectedBuilding, panelDims);
        } else if (selectedVillage != null) {
            panelDims = calculateVillagePanelDimensions(selectedVillage);
            elementCount += renderVillagePanel(10, 120, selectedVillage, panelDims);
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
     * Adds a quad (rectangle) to the vertex buffer.
     *
     * @param x      the x-coordinate
     * @param y      the y-coordinate
     * @param width  the width
     * @param height the height
     * @param color  the color (RGBA)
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
     * @return the number of UI elements added
     */
    private int renderVillagerPanel(float x, float y, Villager villager, PanelDimensions dims) {
        // Background panel - semi-transparent dark gray
        Vector4f panelColor = new Vector4f(0.133f, 0.133f, 0.133f, 0.8f);
        return addQuad(x, y, dims.width, dims.height, panelColor);
    }

    /**
     * Renders a panel showing information about the selected building.
     *
     * @param x        the x-coordinate of the panel
     * @param y        the y-coordinate of the panel
     * @param building the building to display information for
     * @param dims     the panel dimensions
     * @return the number of UI elements added
     */
    private int renderBuildingPanel(float x, float y, Building building, PanelDimensions dims) {
        // Background panel - semi-transparent dark gray
        Vector4f panelColor = new Vector4f(0.133f, 0.133f, 0.133f, 0.8f);
        int elements = 0;

        // Building info panel
        elements += addQuad(x, y, dims.width, dims.height, panelColor);

        // If it's a farm, add progress bars
        if (building instanceof Farm) {
            Farm farm = (Farm) building;
            if (farm.isGrowing()) {
                // Position progress bar properly within the panel
                float barY = y + PANEL_PADDING + 5 * TEXT_LINE_HEIGHT; // Position after relevant text

                // Growth progress bar background (gray)
                Vector4f barBgColor = new Vector4f(0.5f, 0.5f, 0.5f, 0.8f);
                elements += addQuad(x + PANEL_PADDING, barY, dims.width - (2 * PANEL_PADDING), 10, barBgColor);

                // Growth progress bar fill (green)
                Vector4f barFillColor = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f);
                float progress = (float) farm.getGrowthFraction();
                elements += addQuad(x + PANEL_PADDING, barY, (dims.width - (2 * PANEL_PADDING)) * progress, 10, barFillColor);
            }
        }

        return elements;
    }

    /**
     * Renders a panel showing information about the selected village.
     *
     * @param x       the x-coordinate of the panel
     * @param y       the y-coordinate of the panel
     * @param village the village to display information for
     * @param dims    the panel dimensions
     * @return the number of UI elements added
     */
    private int renderVillagePanel(float x, float y, Village village, PanelDimensions dims) {
        // Background panel - semi-transparent dark gray
        Vector4f panelColor = new Vector4f(0.133f, 0.133f, 0.133f, 0.8f);
        return addQuad(x, y, dims.width, dims.height, panelColor);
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

        // Unbind text shader
        if (shader != null) {
            shader.unbind();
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