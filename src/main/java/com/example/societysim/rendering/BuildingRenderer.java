package com.example.societysim.rendering;

import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.Camera;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.util.List;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Responsible for rendering buildings (farms, houses, villages) using OpenGL.
 */
public class BuildingRenderer {
    private ShaderProgram shader;
    private Camera camera;

    // Buffers and vertex arrays
    private int vaoId;
    private int vboId;
    private int eboId;

    // Constants for rendering
    private static final int VERTEX_SIZE = 9; // x, y, z, u, v, r, g, b, a
    private static final int MAX_BUILDINGS = 100;
    private static final int VERTICES_PER_BUILDING = 4; // quad vertices
    private static final int INDICES_PER_BUILDING = 6; // 2 triangles

    // Buffer for building vertices
    private FloatBuffer vertexBuffer;

    // Village border settings
    private static final float VILLAGE_BORDER_WIDTH = 2.0f;
    private static final Vector4f VILLAGE_BORDER_COLOR = new Vector4f(1.0f, 1.0f, 1.0f, 0.8f); // White, semi-transparent
    private static final Vector4f SELECTED_VILLAGE_BORDER_COLOR = new Vector4f(0.0f, 1.0f, 1.0f, 1.0f); // Cyan

    // Progress bar settings
    private static final float PROGRESS_BAR_HEIGHT = 5.0f;
    private static final float PROGRESS_BAR_Y_OFFSET = 5.0f;

    /**
     * Creates a new building renderer.
     *
     * @param camera the camera to use for transformations
     */
    public BuildingRenderer(Camera camera) {
        this.camera = camera;
        init();
    }

    /**
     * Initializes the renderer, setting up shaders and buffers.
     */
    private void init() {
        try {
            // Create custom shader for buildings
            shader = createBuildingShader();

            // Create vertex array object
            vaoId = glGenVertexArrays();
            glBindVertexArray(vaoId);

            // Create vertex buffer object
            vboId = glGenBuffers();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            // Allocate buffer for maximum number of buildings
            glBufferData(GL_ARRAY_BUFFER,
                    MAX_BUILDINGS * VERTICES_PER_BUILDING * VERTEX_SIZE * Float.BYTES,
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

            // Setup indices for quads (each building is a quad made of 2 triangles)
            int[] indices = new int[MAX_BUILDINGS * INDICES_PER_BUILDING];
            for (int i = 0; i < MAX_BUILDINGS; i++) {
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

            // Initialize buffer for vertex data
            vertexBuffer = BufferUtils.createFloatBuffer(MAX_BUILDINGS * VERTICES_PER_BUILDING * VERTEX_SIZE);

            // Initialize line rendering for village borders
            RenderUtils.initLineRendering();

        } catch (Exception e) {
            System.err.println("Error initializing BuildingRenderer: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Creates a custom shader for building rendering.
     *
     * @return the created shader program
     * @throws Exception if shader creation fails
     */
    private ShaderProgram createBuildingShader() throws Exception {
        String vertexShaderSource =
                "#version 330 core\n" +
                        "layout (location = 0) in vec3 position;\n" +
                        "layout (location = 1) in vec2 texCoord;\n" +
                        "layout (location = 2) in vec4 color;\n" +
                        "\n" +
                        "out vec2 fragTexCoord;\n" +
                        "out vec4 fragColor;\n" +
                        "\n" +
                        "uniform mat4 transformMatrix;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    gl_Position = transformMatrix * vec4(position, 1.0);\n" +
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
     * Renders a list of buildings, with an optional selected building highlighted.
     *
     * @param buildings        the list of buildings to render
     * @param selectedBuilding the currently selected building, or null if none
     */
    public void render(List<Building> buildings, Building selectedBuilding) {
        if (buildings == null || buildings.isEmpty()) return;

        // Bind shader and set uniforms
        shader.bind();
        shader.setUniform("transformMatrix", camera.getTransformMatrix());

        // Reset buffer position
        vertexBuffer.clear();

        // Fill buffer with building data
        int buildingCount = 0;
        for (Building building : buildings) {
            // Get building properties
            float x = building.getX();
            float y = building.getY();
            float width = building.getWidth();
            float height = building.getHeight();

            // Determine color based on building type and selection state
            Vector4f color = getBuildingColor(building, selectedBuilding);

            // Add quad vertices for this building
            addQuad(x, y, width, height, color);

            buildingCount++;
            if (buildingCount >= MAX_BUILDINGS) break;
        }

        // Only proceed if we have buildings to render
        if (buildingCount > 0) {
            // Prepare to upload data
            vertexBuffer.flip();

            // Bind VAO
            glBindVertexArray(vaoId);

            // Update vertex data for all buildings
            glBindBuffer(GL_ARRAY_BUFFER, vboId);

            // Upload data to GPU - use the properly sized buffer
            glBufferSubData(GL_ARRAY_BUFFER, 0, vertexBuffer);

            // Draw buildings
            glDrawElements(GL_TRIANGLES, buildingCount * INDICES_PER_BUILDING, GL_UNSIGNED_INT, 0);

            // Unbind
            glBindVertexArray(0);
        }

        // Unbind shader
        shader.unbind();

        // Render progress bars for farms
        for (Building building : buildings) {
            if (building instanceof Farm) {
                renderFarmProgressBar((Farm) building, selectedBuilding == building);
            }
        }
    }

    /**
     * Renders a progress bar for a farm to show growth progress.
     *
     * @param farm       the farm to render progress for
     * @param isSelected whether the farm is currently selected
     */
    private void renderFarmProgressBar(Farm farm, boolean isSelected) {
        // Only render progress bar if farm is growing
        if (farm.isGrowing()) {
            float growthProgress = (float) farm.getGrowthFraction();

            // Position the progress bar above the farm
            float x = farm.getX();
            float y = farm.getY() - PROGRESS_BAR_HEIGHT - PROGRESS_BAR_Y_OFFSET;
            float width = farm.getWidth();

            // Get farm progress bar colors
            Vector4f bgColor = farm.getProgressBarBgColor();
            Vector4f fillColor = farm.getProgressBarFillColor();

            // Make progress bar stand out more if selected
            if (isSelected) {
                fillColor = new Vector4f(0.0f, 1.0f, 1.0f, 0.9f); // Cyan
            }

            // Render the progress bar
            RenderUtils.renderProgressBar(
                    x, y, width, PROGRESS_BAR_HEIGHT,
                    growthProgress, bgColor, fillColor,
                    camera.getTransformMatrix()
            );
        }
    }

    /**
     * Renders village borders for all villages, highlighting the selected village.
     *
     * @param villages        the list of villages to render borders for
     * @param selectedVillage the currently selected village, or null if none
     */
    public void renderVillageBorders(List<Village> villages, Village selectedVillage) {
        if (villages == null || villages.isEmpty()) return;

        // Get the transform matrix from camera
        Matrix4f transformMatrix = camera.getTransformMatrix();

        // Render village borders
        for (Village village : villages) {
            // Get village properties
            float x = village.getX();
            float y = village.getY();
            float size = village.getSizeF();

            // Determine border color based on selection state
            Vector4f borderColor = (village.equals(selectedVillage))
                    ? SELECTED_VILLAGE_BORDER_COLOR
                    : VILLAGE_BORDER_COLOR;

            // Render village outline
            RenderUtils.renderOutline(x, y, size, size, borderColor, transformMatrix, VILLAGE_BORDER_WIDTH);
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
     */
    private void addQuad(float x, float y, float width, float height, Vector4f color) {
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
    }

    /**
     * Determines the color for a building based on type and selection state.
     *
     * @param building         the building
     * @param selectedBuilding the currently selected building or null
     * @return the color as a Vector4f (RGBA)
     */
    private Vector4f getBuildingColor(Building building, Building selectedBuilding) {
        // Default color for buildings (darkgray in RGBA format)
        Vector4f color = new Vector4f(0.2f, 0.2f, 0.2f, 1.0f);

        // Change color based on building type
        if (building instanceof Farm) {
            Farm farm = (Farm) building;

            if (farm.hasProduceReady()) {
                // Farm with ready produce is golden
                color = new Vector4f(0.85f, 0.65f, 0.13f, 1.0f);
            } else if (farm.isGrowing()) {
                // Growing farm is green
                color = new Vector4f(0.0f, 0.5f, 0.0f, 1.0f);
            } else {
                // Empty farm is brown
                color = new Vector4f(0.5f, 0.35f, 0.05f, 1.0f);
            }
        }

        // Highlight selected building
        if (building.equals(selectedBuilding)) {
            color = new Vector4f(0.0f, 1.0f, 1.0f, 1.0f); // cyan
        }

        return color;
    }

    /**
     * Cleans up OpenGL resources.
     */
    public void cleanup() {
        if (shader != null) {
            shader.cleanup();
        }

        // Delete buffers and VAO
        glDeleteBuffers(vboId);
        glDeleteBuffers(eboId);
        glDeleteVertexArrays(vaoId);

        // Clean up line rendering resources
        RenderUtils.cleanup();
    }
}