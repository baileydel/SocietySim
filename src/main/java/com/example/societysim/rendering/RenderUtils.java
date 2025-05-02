package com.example.societysim.rendering;

import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.util.List;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Utility class with static methods for commonly used rendering operations.
 * Provides low-level primitives that can be used by different renderers.
 */
public class RenderUtils {
    // Buffer for line vertices
    private static final int MAX_VERTICES = 1024;
    private static FloatBuffer lineBuffer = BufferUtils.createFloatBuffer(MAX_VERTICES * 7); // x, y, z, r, g, b, a

    // GL objects for line rendering
    private static int lineVaoId = 0;
    private static int lineVboId = 0;
    private static ShaderProgram lineShader = null;

    // GL objects for rectangle rendering
    private static int rectVaoId = 0;
    private static int rectVboId = 0;
    private static int rectEboId = 0;
    private static ShaderProgram rectShader = null;
    private static FloatBuffer rectBuffer = BufferUtils.createFloatBuffer(4 * 9); // 4 vertices, 9 floats per vertex

    /**
     * Initializes the line rendering system.
     * Must be called once before using any line drawing methods.
     *
     * @throws Exception if shader creation fails
     */
    public static void initLineRendering() throws Exception {
        if (lineVaoId != 0) {
            // Already initialized
            return;
        }

        // Create line shader
        lineShader = createLineShader();

        // Create VAO for lines
        lineVaoId = glGenVertexArrays();
        glBindVertexArray(lineVaoId);

        // Create VBO for lines
        lineVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, lineVboId);
        glBufferData(GL_ARRAY_BUFFER, MAX_VERTICES * 7 * Float.BYTES, GL_DYNAMIC_DRAW);

        // Position attribute (x, y, z)
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 7 * Float.BYTES, 0);
        glEnableVertexAttribArray(0);

        // Color attribute (r, g, b, a)
        glVertexAttribPointer(1, 4, GL_FLOAT, false, 7 * Float.BYTES, 3 * Float.BYTES);
        glEnableVertexAttribArray(1);

        // Unbind VAO
        glBindVertexArray(0);

        System.out.println("Line rendering system initialized");
    }

    /**
     * Initializes the rectangle rendering system.
     * Must be called once before using any rectangle drawing methods.
     *
     * @throws Exception if shader creation fails
     */
    public static void initRectangleRendering() throws Exception {
        if (rectVaoId != 0) {
            // Already initialized
            return;
        }

        // Create rectangle shader
        rectShader = createRectangleShader();

        // Create VAO for rectangles
        rectVaoId = glGenVertexArrays();
        glBindVertexArray(rectVaoId);

        // Create VBO for rectangles
        rectVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, rectVboId);
        glBufferData(GL_ARRAY_BUFFER, 4 * 9 * Float.BYTES, GL_DYNAMIC_DRAW);

        // Position attribute (x, y, z)
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 9 * Float.BYTES, 0);
        glEnableVertexAttribArray(0);

        // Texture coordinate attribute (u, v)
        glVertexAttribPointer(1, 2, GL_FLOAT, false, 9 * Float.BYTES, 3 * Float.BYTES);
        glEnableVertexAttribArray(1);

        // Color attribute (r, g, b, a)
        glVertexAttribPointer(2, 4, GL_FLOAT, false, 9 * Float.BYTES, 5 * Float.BYTES);
        glEnableVertexAttribArray(2);

        // Create EBO for rectangle indices
        rectEboId = glGenBuffers();
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, rectEboId);

        // Rectangle is drawn using 2 triangles (6 indices)
        int[] indices = {0, 1, 2, 0, 2, 3}; // Clockwise order
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indices, GL_STATIC_DRAW);

        // Unbind VAO
        glBindVertexArray(0);

        System.out.println("Rectangle rendering system initialized");
    }

    /**
     * Creates a shader program for line rendering.
     *
     * @return the line shader program
     * @throws Exception if shader creation fails
     */
    private static ShaderProgram createLineShader() throws Exception {
        String vertexShaderSource =
                "#version 330 core\n" +
                        "layout (location = 0) in vec3 position;\n" +
                        "layout (location = 1) in vec4 color;\n" +
                        "\n" +
                        "out vec4 fragColor;\n" +
                        "\n" +
                        "uniform mat4 transformMatrix;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    gl_Position = transformMatrix * vec4(position, 1.0);\n" +
                        "    fragColor = color;\n" +
                        "}\n";

        String fragmentShaderSource =
                "#version 330 core\n" +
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
     * Creates a shader program for rectangle rendering.
     *
     * @return the rectangle shader program
     * @throws Exception if shader creation fails
     */
    private static ShaderProgram createRectangleShader() throws Exception {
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
     * Renders a line between two points.
     *
     * @param x1 start x-coordinate
     * @param y1 start y-coordinate
     * @param x2 end x-coordinate
     * @param y2 end y-coordinate
     * @param color line color (RGBA)
     * @param transformMatrix projection-view matrix
     * @param lineWidth line width in pixels
     */
    public static void renderLine(float x1, float y1, float x2, float y2, Vector4f color,
                                  Matrix4f transformMatrix, float lineWidth) {
        if (lineShader == null) {
            System.err.println("Line shader not initialized. Call initLineRendering() first.");
            return;
        }

        // Reset buffer position
        lineBuffer.clear();

        // Add first point
        lineBuffer.put(x1).put(y1).put(0.0f);
        lineBuffer.put(color.x).put(color.y).put(color.z).put(color.w);

        // Add second point
        lineBuffer.put(x2).put(y2).put(0.0f);
        lineBuffer.put(color.x).put(color.y).put(color.z).put(color.w);

        // Flip buffer for reading
        lineBuffer.flip();

        // Set line width
        glLineWidth(lineWidth);

        // Bind shader and set uniforms
        lineShader.bind();
        lineShader.setUniform("transformMatrix", transformMatrix);

        // Bind VAO
        glBindVertexArray(lineVaoId);

        // Update buffer data
        glBindBuffer(GL_ARRAY_BUFFER, lineVboId);
        glBufferSubData(GL_ARRAY_BUFFER, 0, lineBuffer);

        // Draw line
        glDrawArrays(GL_LINES, 0, 2);

        // Unbind VAO and shader
        glBindVertexArray(0);
        lineShader.unbind();

        // Reset line width
        glLineWidth(1.0f);
    }

    /**
     * Renders a rectangle (quad) on the screen.
     *
     * @param x the x-coordinate of the top-left corner
     * @param y the y-coordinate of the top-left corner
     * @param width the width of the rectangle
     * @param height the height of the rectangle
     * @param color the color of the rectangle (RGBA)
     * @param transformMatrix projection-view matrix
     */
    public static void renderRectangle(float x, float y, float width, float height,
                                       Vector4f color, Matrix4f transformMatrix) {
        try {
            if (rectShader == null) {
                initRectangleRendering();
            }

            // Reset buffer position
            rectBuffer.clear();

            // Add the four vertices (counterclockwise order)
            // Top-left
            rectBuffer.put(x).put(y).put(0.0f);                    // Position
            rectBuffer.put(0.0f).put(0.0f);                        // Texture coordinates
            rectBuffer.put(color.x).put(color.y).put(color.z).put(color.w); // Color

            // Top-right
            rectBuffer.put(x + width).put(y).put(0.0f);
            rectBuffer.put(1.0f).put(0.0f);
            rectBuffer.put(color.x).put(color.y).put(color.z).put(color.w);

            // Bottom-right
            rectBuffer.put(x + width).put(y + height).put(0.0f);
            rectBuffer.put(1.0f).put(1.0f);
            rectBuffer.put(color.x).put(color.y).put(color.z).put(color.w);

            // Bottom-left
            rectBuffer.put(x).put(y + height).put(0.0f);
            rectBuffer.put(0.0f).put(1.0f);
            rectBuffer.put(color.x).put(color.y).put(color.z).put(color.w);

            // Flip buffer for reading
            rectBuffer.flip();

            // Bind shader and set uniforms
            rectShader.bind();
            rectShader.setUniform("transformMatrix", transformMatrix);

            // Bind VAO
            glBindVertexArray(rectVaoId);

            // Update buffer data
            glBindBuffer(GL_ARRAY_BUFFER, rectVboId);
            glBufferSubData(GL_ARRAY_BUFFER, 0, rectBuffer);

            // Draw rectangle (2 triangles)
            glDrawElements(GL_TRIANGLES, 6, GL_UNSIGNED_INT, 0);

            // Unbind VAO and shader
            glBindVertexArray(0);
            rectShader.unbind();
        } catch (Exception e) {
            System.err.println("Error rendering rectangle: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Renders an outline around a rectangular area.
     *
     * @param x left x-coordinate
     * @param y top y-coordinate
     * @param width width of the rectangle
     * @param height height of the rectangle
     * @param color outline color (RGBA)
     * @param transformMatrix projection-view matrix
     * @param lineWidth line width in pixels
     */
    public static void renderOutline(float x, float y, float width, float height, Vector4f color,
                                     Matrix4f transformMatrix, float lineWidth) {
        // Draw top line
        renderLine(x, y, x + width, y, color, transformMatrix, lineWidth);

        // Draw right line
        renderLine(x + width, y, x + width, y + height, color, transformMatrix, lineWidth);

        // Draw bottom line
        renderLine(x + width, y + height, x, y + height, color, transformMatrix, lineWidth);

        // Draw left line
        renderLine(x, y + height, x, y, color, transformMatrix, lineWidth);
    }

    /**
     * Cleans up OpenGL resources.
     * Should be called when the application is shutting down.
     */
    public static void cleanup() {
        if (lineShader != null) {
            lineShader.cleanup();
            lineShader = null;
        }

        if (lineVboId != 0) {
            glDeleteBuffers(lineVboId);
            lineVboId = 0;
        }

        if (lineVaoId != 0) {
            glDeleteVertexArrays(lineVaoId);
            lineVaoId = 0;
        }

        if (rectShader != null) {
            rectShader.cleanup();
            rectShader = null;
        }

        if (rectVboId != 0) {
            glDeleteBuffers(rectVboId);
            rectVboId = 0;
        }

        if (rectEboId != 0) {
            glDeleteBuffers(rectEboId);
            rectEboId = 0;
        }

        if (rectVaoId != 0) {
            glDeleteVertexArrays(rectVaoId);
            rectVaoId = 0;
        }
    }
}