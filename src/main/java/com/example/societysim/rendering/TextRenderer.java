package com.example.societysim.rendering;

import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBTTAlignedQuad;
import org.lwjgl.stb.STBTTBakedChar;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;
import static org.lwjgl.stb.STBTruetype.*;
import static org.lwjgl.system.MemoryUtil.*;

/**
 * Handles font loading and text rendering using OpenGL and STB TrueType.
 */
public class TextRenderer {
    // Font texture and character data
    private int fontTextureId;
    private STBTTBakedChar.Buffer charData;
    private ShaderProgram shader;

    // Font dimensions
    private final int BITMAP_WIDTH = 512;
    private final int BITMAP_HEIGHT = 512;
    private final int FIRST_CHAR = 32; // ASCII space
    private final int NUM_CHARS = 96;  // ASCII printable characters

    // Vertex buffers
    private int vaoId;
    private int vboId;

    /**
     * Creates a new text renderer.
     */
    public TextRenderer() {
        init();
    }

    /**
     * Initializes the text renderer by loading a font and setting up OpenGL objects.
     */
    private void init() {
        try {
            // Create custom shader for text rendering
            shader = createTextShader();

            // Load and bake font
            loadFont("C:\\Users\\Bailey\\Desktop\\SocietySim\\src\\main\\resources\\Roboto-Black.ttf");

            // Set up vertex arrays for text rendering
            setupTextRendering();
        } catch (Exception e) {
            System.err.println("Error initializing TextRenderer: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Creates a shader program for text rendering.
     *
     * @return the created shader program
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
     * Loads a TrueType font and creates a texture atlas.
     *
     * @param fontPath the path to the font file
     * @throws IOException if the font cannot be loaded
     */
    private void loadFont(String fontPath) throws IOException {
        // Load font file
        Path path = Paths.get(fontPath);
        byte[] fontData = Files.readAllBytes(path);
        ByteBuffer fontBuffer = BufferUtils.createByteBuffer(fontData.length);
        fontBuffer.put(fontData);
        fontBuffer.flip();

        // Create bitmap buffer for the font atlas
        ByteBuffer bitmap = BufferUtils.createByteBuffer(BITMAP_WIDTH * BITMAP_HEIGHT);

        // Create char data buffer
        charData = STBTTBakedChar.malloc(NUM_CHARS);

        // Bake font bitmap
        int result = stbtt_BakeFontBitmap(
                fontBuffer,
                24.0f,          // Font height in pixels
                bitmap,
                BITMAP_WIDTH,
                BITMAP_HEIGHT,
                FIRST_CHAR,     // First character to bake
                charData        // Character data buffer
        );

        if (result <= 0) {
            throw new IOException("Failed to bake font bitmap");
        }

        // Create OpenGL texture for the font atlas
        fontTextureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, fontTextureId);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_ALPHA, BITMAP_WIDTH, BITMAP_HEIGHT, 0, GL_ALPHA, GL_UNSIGNED_BYTE, bitmap);

        // Set texture parameters
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);

        // Unbind texture
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    /**
     * Sets up OpenGL objects for text rendering.
     */
    private void setupTextRendering() {
        // Create VAO for text quads
        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);

        // Create VBO for text quads
        vboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboId);

        // Allocate buffer for a single quad (4 vertices)
        // Each vertex has position (3 floats) and texture coordinates (2 floats)
        glBufferData(GL_ARRAY_BUFFER, 4 * 5 * Float.BYTES, GL_DYNAMIC_DRAW);

        // Position attribute
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 5 * Float.BYTES, 0);
        glEnableVertexAttribArray(0);

        // Texture coordinate attribute
        glVertexAttribPointer(1, 2, GL_FLOAT, false, 5 * Float.BYTES, 3 * Float.BYTES);
        glEnableVertexAttribArray(1);

        // Unbind VAO
        glBindVertexArray(0);
    }

    /**
     * Renders text at the specified position with the given color.
     *
     * @param text the text to render
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param scale the text scale
     * @param color the text color (RGBA)
     */
    public void renderText(String text, float x, float y, float scale, Vector4f color) {
        // Bind our shader
        shader.bind();

        // Set color uniform
        shader.setUniform("textColor", color);

        // Set smoothing factor
        shader.setUniform("smoothing", 0.1f);

        // Activate texture unit 0
        glActiveTexture(GL_TEXTURE0);

        // Bind texture
        glBindTexture(GL_TEXTURE_2D, fontTextureId);

        // Set font texture uniform
        shader.setUniform("fontTexture", 0);

        // Bind VAO
        glBindVertexArray(vaoId);

        // Enable alpha blending
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        try (MemoryStack stack = MemoryStack.stackPush()) {
            // Cursor position
            FloatBuffer xpos = stack.floats(x);
            FloatBuffer ypos = stack.floats(y);

            // Character quad
            STBTTAlignedQuad q = STBTTAlignedQuad.mallocStack(stack);

            // Render each character
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);

                // Skip characters outside the baked range
                if (c < FIRST_CHAR || c >= FIRST_CHAR + NUM_CHARS) {
                    continue;
                }

                // Get character quad
                stbtt_GetBakedQuad(charData, BITMAP_WIDTH, BITMAP_HEIGHT, c - FIRST_CHAR, xpos, ypos, q, true);

                // Apply scale
                float x0 = q.x0() * scale;
                float y0 = q.y0() * scale;
                float x1 = q.x1() * scale;
                float y1 = q.y1() * scale;

                // Create vertex buffer
                FloatBuffer vertices = stack.mallocFloat(4 * 5);

                // Top-left vertex
                vertices.put(x0).put(y0).put(0.0f);    // Position
                vertices.put(q.s0()).put(q.t0());      // Texture coordinates

                // Top-right vertex
                vertices.put(x1).put(y0).put(0.0f);
                vertices.put(q.s1()).put(q.t0());

                // Bottom-right vertex
                vertices.put(x1).put(y1).put(0.0f);
                vertices.put(q.s1()).put(q.t1());

                // Bottom-left vertex
                vertices.put(x0).put(y1).put(0.0f);
                vertices.put(q.s0()).put(q.t1());

                // Flip buffer for reading
                vertices.flip();

                // Update VBO with new vertex data
                glBindBuffer(GL_ARRAY_BUFFER, vboId);
                glBufferSubData(GL_ARRAY_BUFFER, 0, vertices);

                // Draw the character quad
                glDrawArrays(GL_TRIANGLE_FAN, 0, 4);
            }
        }

        // Clean up
        glBindVertexArray(0);
        glBindTexture(GL_TEXTURE_2D, 0);
        shader.unbind();
    }

    /**
     * Calculates the width of the given text string.
     *
     * @param text the text to measure
     * @param scale the text scale
     * @return the width of the text in pixels
     */
    public float calculateTextWidth(String text, float scale) {
        float width = 0;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer xpos = stack.floats(0);
            FloatBuffer ypos = stack.floats(0);
            STBTTAlignedQuad q = STBTTAlignedQuad.mallocStack(stack);

            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);

                if (c < FIRST_CHAR || c >= FIRST_CHAR + NUM_CHARS) {
                    continue;
                }

                float x0 = xpos.get(0);
                stbtt_GetBakedQuad(charData, BITMAP_WIDTH, BITMAP_HEIGHT, c - FIRST_CHAR, xpos, ypos, q, true);

                width = Math.max(width, xpos.get(0) - x0);
            }
        }

        return width * scale;
    }

    /**
     * Calculates the height of the given text string.
     *
     * @param scale the text scale
     * @return the height of the text in pixels
     */
    public float calculateTextHeight(float scale) {
        // For simplicity, we'll use a fixed height based on the font size
        // In a more advanced implementation, we'd measure the actual character height
        return 24.0f * scale;
    }

    /**
     * Cleans up OpenGL resources.
     */
    public void cleanup() {
        // Delete texture
        glDeleteTextures(fontTextureId);

        // Delete buffers and VAO
        glDeleteBuffers(vboId);
        glDeleteVertexArrays(vaoId);

        // Clean up shader
        if (shader != null) {
            shader.cleanup();
        }

        // Free STB resources
        if (charData != null) {
            charData.free();
        }
    }

    /**
     * Gets the shader program used by this text renderer.
     *
     * @return the shader program
     */
    public ShaderProgram getShader() {
        return shader;
    }
}