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

/**
 * Utility class with static methods for commonly used rendering operations.
 * Provides low-level primitives that can be used by different renderers.
 */
public class RenderUtils {
    // Buffer for line vertices
    private static final int MAX_VERTICES = 1024;
    private static FloatBuffer lineBuffer = BufferUtils.createFloatBuffer(MAX_VERTICES * 7); // x, y, z, r, g, b, a

    // GL objects for line rendering (no VAO for OpenGL 2.1 compatibility)
    private static int lineVboId = 0;
    private static ShaderProgram lineShader = null;

    // GL objects for rectangle rendering (no VAO for OpenGL 2.1 compatibility)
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
        if (lineVboId != 0) {
            // Already initialized
            return;
        }

        // Create line shader
        lineShader = createLineShader();

        // Create VBO for lines (no VAO for OpenGL 2.1 compatibility)
        lineVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, lineVboId);
        glBufferData(GL_ARRAY_BUFFER, MAX_VERTICES * 7 * Float.BYTES, GL_DYNAMIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        System.out.println("Line rendering system initialized");
    }

    /**
     * Initializes the rectangle rendering system.
     * Must be called once before using any rectangle drawing methods.
     *
     * @throws Exception if shader creation fails
     */
    public static void initRectangleRendering() throws Exception {
        if (rectVboId != 0) {
            // Already initialized
            return;
        }

        // Create rectangle shader
        rectShader = createRectangleShader();

        // Create VBO for rectangles (no VAO for OpenGL 2.1 compatibility)
        rectVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, rectVboId);
        glBufferData(GL_ARRAY_BUFFER, 4 * 9 * Float.BYTES, GL_DYNAMIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        // Create EBO for rectangle indices
        rectEboId = glGenBuffers();
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, rectEboId);

        // Rectangle is drawn using 2 triangles (6 indices)
        int[] indices = {0, 1, 2, 0, 2, 3}; // Clockwise order
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indices, GL_STATIC_DRAW);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);

        System.out.println("Rectangle rendering system initialized");
    }

    /**
     * Creates a shader program for line rendering.
     *
     * @return the line shader program
     * @throws Exception if shader creation fails
     */
    private static ShaderProgram createLineShader() throws Exception {
        // Use OpenGL 2.1 compatible shaders for macOS compatibility
        String vertexShaderSource =
                "#version 120\n" +
                        "attribute vec3 position;\n" +
                        "attribute vec4 color;\n" +
                        "\n" +
                        "varying vec4 fragColor;\n" +
                        "\n" +
                        "uniform mat4 transformMatrix;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    gl_Position = transformMatrix * vec4(position, 1.0);\n" +
                        "    fragColor = color;\n" +
                        "}\n";

        String fragmentShaderSource =
                "#version 120\n" +
                        "varying vec4 fragColor;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    gl_FragColor = fragColor;\n" +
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
        // Use OpenGL 2.1 compatible shaders for macOS compatibility
        String vertexShaderSource =
                "#version 120\n" +
                        "attribute vec3 position;\n" +
                        "attribute vec2 texCoord;\n" +
                        "attribute vec4 color;\n" +
                        "\n" +
                        "varying vec2 fragTexCoord;\n" +
                        "varying vec4 fragColor;\n" +
                        "\n" +
                        "uniform mat4 transformMatrix;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    gl_Position = transformMatrix * vec4(position, 1.0);\n" +
                        "    fragTexCoord = texCoord;\n" +
                        "    fragColor = color;\n" +
                        "}\n";

        String fragmentShaderSource =
                "#version 120\n" +
                        "varying vec2 fragTexCoord;\n" +
                        "varying vec4 fragColor;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    gl_FragColor = fragColor;\n" +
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

        // Update buffer data and set up vertex attributes manually without VAO
        glBindBuffer(GL_ARRAY_BUFFER, lineVboId);
        glBufferSubData(GL_ARRAY_BUFFER, 0, lineBuffer);

        // Set up vertex attributes manually
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 7 * Float.BYTES, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(2, 4, GL_FLOAT, false, 7 * Float.BYTES, 3 * Float.BYTES);
        glEnableVertexAttribArray(2);

        // Draw line
        glDrawArrays(GL_LINES, 0, 2);

        // Clean up vertex attributes
        glDisableVertexAttribArray(0);
        glDisableVertexAttribArray(2);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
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

            // Update buffer data and set up vertex attributes manually without VAO
            glBindBuffer(GL_ARRAY_BUFFER, rectVboId);
            glBufferSubData(GL_ARRAY_BUFFER, 0, rectBuffer);

            // Set up vertex attributes manually
            glVertexAttribPointer(0, 3, GL_FLOAT, false, 9 * Float.BYTES, 0);
            glEnableVertexAttribArray(0);
            glVertexAttribPointer(1, 2, GL_FLOAT, false, 9 * Float.BYTES, 3 * Float.BYTES);
            glEnableVertexAttribArray(1);
            glVertexAttribPointer(2, 4, GL_FLOAT, false, 9 * Float.BYTES, 5 * Float.BYTES);
            glEnableVertexAttribArray(2);

            // Bind EBO for rectangle indices
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, rectEboId);

            // Draw rectangle (2 triangles)
            glDrawElements(GL_TRIANGLES, 6, GL_UNSIGNED_INT, 0);

            // Clean up vertex attributes and buffers
            glDisableVertexAttribArray(0);
            glDisableVertexAttribArray(1);
            glDisableVertexAttribArray(2);
            glBindBuffer(GL_ARRAY_BUFFER, 0);
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
            rectShader.unbind();
        } catch (Exception e) {
            System.err.println("Error rendering rectangle: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Renders a progress bar with background and fill color.
     *
     * @param x the x-coordinate of the top-left corner
     * @param y the y-coordinate of the top-left corner
     * @param width the total width of the progress bar
     * @param height the height of the progress bar
     * @param progress the progress value between 0.0 and 1.0
     * @param bgColor the background color (RGBA)
     * @param fillColor the fill color (RGBA)
     * @param transformMatrix projection-view matrix
     */
    public static void renderProgressBar(float x, float y, float width, float height,
                                         float progress, Vector4f bgColor, Vector4f fillColor,
                                         Matrix4f transformMatrix) {
        // Clamp progress to valid range
        progress = Math.max(0.0f, Math.min(1.0f, progress));

        // Render background rectangle
        renderRectangle(x, y, width, height, bgColor, transformMatrix);

        // Render fill rectangle based on progress
        if (progress > 0.0f) {
            float fillWidth = width * progress;
            renderRectangle(x, y, fillWidth, height, fillColor, transformMatrix);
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
     * Renders a path between two points with a dashed line.
     *
     * @param startX start x-coordinate
     * @param startY start y-coordinate
     * @param endX end x-coordinate
     * @param endY end y-coordinate
     * @param color path color (RGBA)
     * @param transformMatrix projection-view matrix
     * @param lineWidth line width in pixels
     * @param dashLength length of each dash
     * @param gapLength length of gap between dashes
     */
    public static void renderPath(float startX, float startY, float endX, float endY, Vector4f color,
                                  Matrix4f transformMatrix, float lineWidth, float dashLength, float gapLength) {
        if (lineShader == null) {
            System.err.println("Line shader not initialized. Call initLineRendering() first.");
            return;
        }

        // Calculate total distance
        float dx = endX - startX;
        float dy = endY - startY;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        // Calculate normalized direction vector
        float dirX = dx / distance;
        float dirY = dy / distance;

        // Draw dashed line segments
        float dashPeriod = dashLength + gapLength;
        int numSegments = (int) (distance / dashPeriod) + 1;

        for (int i = 0; i < numSegments; i++) {
            // Calculate start and end of this dash
            float dashStartDistance = i * dashPeriod;
            float dashEndDistance = dashStartDistance + dashLength;

            // Clamp to total path distance
            if (dashStartDistance >= distance) break;
            if (dashEndDistance > distance) dashEndDistance = distance;

            // Convert distances to coordinates
            float dashStartX = startX + dirX * dashStartDistance;
            float dashStartY = startY + dirY * dashStartDistance;
            float dashEndX = startX + dirX * dashEndDistance;
            float dashEndY = startY + dirY * dashEndDistance;

            // Draw this dash
            renderLine(dashStartX, dashStartY, dashEndX, dashEndY, color, transformMatrix, lineWidth);
        }
    }

    /**
     * Renders a circle at the specified position.
     *
     * @param centerX center x-coordinate
     * @param centerY center y-coordinate
     * @param radius radius of the circle
     * @param segments number of line segments to use
     * @param color circle color (RGBA)
     * @param transformMatrix projection-view matrix
     * @param lineWidth line width in pixels
     */
    public static void renderCircle(float centerX, float centerY, float radius, int segments,
                                    Vector4f color, Matrix4f transformMatrix, float lineWidth) {
        if (lineShader == null) {
            System.err.println("Line shader not initialized. Call initLineRendering() first.");
            return;
        }

        // We need at least 8 segments for a proper circle
        segments = Math.max(8, segments);

        // Calculate vertices for a circle
        float[] vertices = new float[segments * 2 * 7]; // x,y,z,r,g,b,a per vertex, 2 vertices per segment

        float angleStep = (float) (2.0f * Math.PI / segments);

        for (int i = 0; i < segments; i++) {
            float angle1 = i * angleStep;
            float angle2 = (i + 1) * angleStep;

            float x1 = centerX + radius * (float) Math.cos(angle1);
            float y1 = centerY + radius * (float) Math.sin(angle1);
            float x2 = centerX + radius * (float) Math.cos(angle2);
            float y2 = centerY + radius * (float) Math.sin(angle2);

            // First vertex of the segment
            int idx = i * 2 * 7;
            vertices[idx + 0] = x1;
            vertices[idx + 1] = y1;
            vertices[idx + 2] = 0.0f;
            vertices[idx + 3] = color.x;
            vertices[idx + 4] = color.y;
            vertices[idx + 5] = color.z;
            vertices[idx + 6] = color.w;

            // Second vertex of the segment
            idx += 7;
            vertices[idx + 0] = x2;
            vertices[idx + 1] = y2;
            vertices[idx + 2] = 0.0f;
            vertices[idx + 3] = color.x;
            vertices[idx + 4] = color.y;
            vertices[idx + 5] = color.z;
            vertices[idx + 6] = color.w;
        }

        // Create a buffer for the vertices
        FloatBuffer vertexBuffer = BufferUtils.createFloatBuffer(vertices.length);
        vertexBuffer.put(vertices);
        vertexBuffer.flip();

        // Set line width
        glLineWidth(lineWidth);

        // Bind shader and set uniforms
        lineShader.bind();
        lineShader.setUniform("transformMatrix", transformMatrix);

        // Update buffer data and set up vertex attributes manually without VAO
        glBindBuffer(GL_ARRAY_BUFFER, lineVboId);
        glBufferSubData(GL_ARRAY_BUFFER, 0, vertexBuffer);

        // Set up vertex attributes manually
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 7 * Float.BYTES, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(2, 4, GL_FLOAT, false, 7 * Float.BYTES, 3 * Float.BYTES);
        glEnableVertexAttribArray(2);

        // Draw circle segments
        glDrawArrays(GL_LINES, 0, segments * 2);

        // Clean up vertex attributes
        glDisableVertexAttribArray(0);
        glDisableVertexAttribArray(2);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        lineShader.unbind();

        // Reset line width
        glLineWidth(1.0f);
    }

    /**
     * Renders a filled circle at the specified position.
     *
     * @param centerX center x-coordinate
     * @param centerY center y-coordinate
     * @param radius radius of the circle
     * @param segments number of triangle segments to use
     * @param color circle color (RGBA)
     * @param transformMatrix projection-view matrix
     */
    public static void renderFilledCircle(float centerX, float centerY, float radius, int segments,
                                          Vector4f color, Matrix4f transformMatrix) {
        if (lineShader == null) {
            System.err.println("Line shader not initialized. Call initLineRendering() first.");
            return;
        }

        // We need at least 8 segments for a proper circle
        segments = Math.max(8, segments);

        // Calculate vertices for a filled circle (triangle fan)
        float[] vertices = new float[segments * 3 * 7]; // x,y,z,r,g,b,a per vertex, 3 vertices per triangle

        float angleStep = (float) (2.0f * Math.PI / segments);

        for (int i = 0; i < segments; i++) {
            float angle1 = i * angleStep;
            float angle2 = (i + 1) * angleStep;

            float x1 = centerX + radius * (float) Math.cos(angle1);
            float y1 = centerY + radius * (float) Math.sin(angle1);
            float x2 = centerX + radius * (float) Math.cos(angle2);
            float y2 = centerY + radius * (float) Math.sin(angle2);

            // First vertex (center)
            int idx = i * 3 * 7;
            vertices[idx + 0] = centerX;
            vertices[idx + 1] = centerY;
            vertices[idx + 2] = 0.0f;
            vertices[idx + 3] = color.x;
            vertices[idx + 4] = color.y;
            vertices[idx + 5] = color.z;
            vertices[idx + 6] = color.w;

            // Second vertex (edge point 1)
            idx += 7;
            vertices[idx + 0] = x1;
            vertices[idx + 1] = y1;
            vertices[idx + 2] = 0.0f;
            vertices[idx + 3] = color.x;
            vertices[idx + 4] = color.y;
            vertices[idx + 5] = color.z;
            vertices[idx + 6] = color.w;

            // Third vertex (edge point 2)
            idx += 7;
            vertices[idx + 0] = x2;
            vertices[idx + 1] = y2;
            vertices[idx + 2] = 0.0f;
            vertices[idx + 3] = color.x;
            vertices[idx + 4] = color.y;
            vertices[idx + 5] = color.z;
            vertices[idx + 6] = color.w;
        }

        // Create a buffer for the vertices
        FloatBuffer vertexBuffer = BufferUtils.createFloatBuffer(vertices.length);
        vertexBuffer.put(vertices);
        vertexBuffer.flip();

        // Bind shader and set uniforms
        lineShader.bind();
        lineShader.setUniform("transformMatrix", transformMatrix);

        // Update buffer data and set up vertex attributes manually without VAO
        glBindBuffer(GL_ARRAY_BUFFER, lineVboId);
        glBufferSubData(GL_ARRAY_BUFFER, 0, vertexBuffer);

        // Set up vertex attributes manually
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 7 * Float.BYTES, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(2, 4, GL_FLOAT, false, 7 * Float.BYTES, 3 * Float.BYTES);
        glEnableVertexAttribArray(2);

        // Draw filled circle
        glDrawArrays(GL_TRIANGLES, 0, segments * 3);

        // Clean up vertex attributes
        glDisableVertexAttribArray(0);
        glDisableVertexAttribArray(2);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        lineShader.unbind();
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
    public static void renderDirectionalPath(float startX, float startY, float endX, float endY, Vector4f color,
                                             Matrix4f transformMatrix, float lineWidth) {
        // Draw dashed path line
        renderPath(startX, startY, endX, endY, color, transformMatrix, lineWidth, 10.0f, 5.0f);

        // Draw circle at the end
        float circleRadius = 5.0f;
        renderFilledCircle(endX, endY, circleRadius, 12, color, transformMatrix);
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

        // No VAO cleanup needed for OpenGL 2.1 compatibility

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

        // No VAO cleanup needed for OpenGL 2.1 compatibility
    }
}