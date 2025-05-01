package com.example.societysim.rendering;

import com.example.societysim.engine.Camera;
import com.example.societysim.entity.Villager;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.util.List;

import static org.lwjgl.glfw.GLFW.glfwSwapInterval;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Responsible for rendering entities (villagers, items) using OpenGL.
 */
public class EntityRenderer {
    private ShaderProgram shader;
    private Camera camera;

    // Buffers and vertex arrays
    private int vaoId;
    private int vboId;
    private int eboId;

    // Constants for rendering
    private static final int VERTEX_SIZE = 9; // x, y, z, u, v, r, g, b, a
    private static final int MAX_ENTITIES = 1000;
    private static final int VERTICES_PER_ENTITY = 4; // quad vertices
    private static final int INDICES_PER_ENTITY = 6; // 2 triangles

    // Buffer for entity vertices
    private FloatBuffer vertexBuffer;

    /**
     * Creates a new entity renderer.
     *
     * @param camera the camera to use for transformations
     */
    public EntityRenderer(Camera camera) {
        this.camera = camera;
        init();
    }

    /**
     * Initializes the renderer, setting up shaders and buffers.
     */
    private void init() {
        try {
            glfwSwapInterval(0);

            // Create custom shader for entities
            shader = createEntityShader();

            // Create vertex array object
            vaoId = glGenVertexArrays();
            glBindVertexArray(vaoId);

            // Create vertex buffer object
            vboId = glGenBuffers();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            // Allocate buffer for maximum number of entities
            glBufferData(GL_ARRAY_BUFFER,
                    MAX_ENTITIES * VERTICES_PER_ENTITY * VERTEX_SIZE * Float.BYTES,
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

            // Setup indices for quads (each entity is a quad made of 2 triangles)
            int[] indices = new int[MAX_ENTITIES * INDICES_PER_ENTITY];
            for (int i = 0; i < MAX_ENTITIES; i++) {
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

            // Initialize buffer for vertex data - properly created with BufferUtils
            vertexBuffer = BufferUtils.createFloatBuffer(MAX_ENTITIES * VERTICES_PER_ENTITY * VERTEX_SIZE);

        } catch (Exception e) {
            System.err.println("Error initializing EntityRenderer: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Creates a custom shader for entity rendering.
     *
     * @return the created shader program
     * @throws Exception if shader creation fails
     */
    private ShaderProgram createEntityShader() throws Exception {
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
     * Renders a list of villagers, with an optional selected villager highlighted.
     *
     * @param villagers the list of villagers to render
     * @param selectedVillager the currently selected villager, or null if none
     */
    public void render(List<Villager> villagers, Villager selectedVillager) {
        if (villagers == null || villagers.isEmpty()) return;

        // Bind shader and set uniforms
        shader.bind();
        shader.setUniform("transformMatrix", camera.getTransformMatrix());

        // Reset buffer position
        vertexBuffer.clear();

        // Fill buffer with villager data
        int entityCount = 0;
        for (Villager villager : villagers) {
            if (!villager.isAlive()) continue;

            // Get villager properties
            float x = villager.getX();
            float y = villager.getY();
            float size = villager.getSize();

            // Determine color based on selection state and role
            Vector4f color = getVillagerColor(villager, selectedVillager);

            // Add quad vertices for this villager
            addQuad(x, y, size, size, color);

            entityCount++;
            if (entityCount >= MAX_ENTITIES) break;
        }

        // Only proceed if we have entities to render
        if (entityCount > 0) {
            // Prepare buffer for reading
            vertexBuffer.flip();

            // Bind VAO
            glBindVertexArray(vaoId);

            // Update vertex data
            glBindBuffer(GL_ARRAY_BUFFER, vboId);

            // Upload data to GPU
            glBufferSubData(GL_ARRAY_BUFFER, 0, vertexBuffer);

            // Draw entities
            glDrawElements(GL_TRIANGLES, entityCount * INDICES_PER_ENTITY, GL_UNSIGNED_INT, 0);

            // Unbind
            glBindVertexArray(0);
        }

        // Unbind shader
        shader.unbind();
    }

    /**
     * Adds a quad (rectangle) to the vertex buffer.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     * @param color the color (RGBA)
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
     * Determines the color for a villager based on role and selection state.
     *
     * @param villager the villager
     * @param selectedVillager the currently selected villager or null
     * @return the color as a Vector4f (RGBA)
     */
    private Vector4f getVillagerColor(Villager villager, Villager selectedVillager) {
        // Default color for villagers (sandybrown in RGBA format)
        Vector4f color = new Vector4f(0.956f, 0.643f, 0.376f, 1.0f);

        // Change color based on role
        String role = villager.getRole();
        if ("Farmer".equals(role)) {
            color = new Vector4f(0.133f, 0.545f, 0.133f, 1.0f); // forestgreen
        } else if ("Baker".equals(role)) {
            color = new Vector4f(0.823f, 0.411f, 0.117f, 1.0f); // chocolate
        }

        // Highlight selected villager
        if (villager.equals(selectedVillager)) {
            color = new Vector4f(1.0f, 0.843f, 0.0f, 1.0f); // gold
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
    }
}