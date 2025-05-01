package com.example.societysim.rendering;

import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBTTAlignedQuad;
import org.lwjgl.stb.STBTTBakedChar;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glVertexAttribPointer;
import static org.lwjgl.opengl.GL30.*;
import static org.lwjgl.stb.STBTruetype.stbtt_BakeFontBitmap;
import static org.lwjgl.stb.STBTruetype.stbtt_GetBakedQuad;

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

    // Debug flag
    private boolean initialized = false;
    private String initErrorMessage = null;

    /**
     * Creates a new text renderer.
     */
    public TextRenderer() {
        try {
            init();
            initialized = true;
        } catch (Exception e) {
            initErrorMessage = "Error initializing TextRenderer: " + e.getMessage();
            e.printStackTrace();
        }
    }

    /**
     * Initializes the text renderer by loading a font and setting up OpenGL objects.
     */
    private void init() throws Exception {
        // Create custom shader for text rendering
        shader = createTextShader();

        // Load and bake font
        loadFont("fonts/arial.ttf"); // Try to load from resources folder

        // Set up vertex arrays for text rendering
        setupTextRendering();

        System.out.println("TextRenderer initialized successfully");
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
                        "\n" +
                        "void main() {\n" +
                        "    float alpha = texture(fontTexture, fragTexCoord).r;\n" +
                        "    outColor = vec4(textColor.rgb, textColor.a * alpha);\n" +
                        "}\n";

        return new ShaderProgram(vertexShaderSource, fragmentShaderSource);
    }

    /**
     * Loads a TrueType font and creates a texture atlas.
     * Tries multiple locations to find the font file.
     *
     * @param fontPath the path to the font file
     * @throws IOException if the font cannot be loaded
     */
    private void loadFont(String fontPath) throws IOException {
        ByteBuffer fontBuffer = null;

        // Try multiple ways to load the font
        try {
            // Try to load from resources
            try (InputStream is = getClass().getClassLoader().getResourceAsStream(fontPath)) {
                if (is != null) {
                    try (ReadableByteChannel channel = Channels.newChannel(is)) {
                        fontBuffer = loadFromChannel(channel);
                        System.out.println("Font loaded from resources: " + fontPath);
                    }
                }
            }

            // Try to load from file system if resource loading failed
            if (fontBuffer == null) {
                Path path = Paths.get(fontPath);
                if (Files.exists(path)) {
                    try (SeekableByteChannel channel = Files.newByteChannel(path)) {
                        fontBuffer = loadFromChannel(channel);
                        System.out.println("Font loaded from file system: " + fontPath);
                    }
                }
            }

            // Try with default system fonts if previous attempts failed
            if (fontBuffer == null) {
                String[] fallbackPaths = {
                        "C:/Windows/Fonts/arial.ttf", // Windows
                        "/System/Library/Fonts/Helvetica.ttc", // macOS
                        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf" // Linux
                };

                for (String fallbackPath : fallbackPaths) {
                    Path path = Paths.get(fallbackPath);
                    if (Files.exists(path)) {
                        try (SeekableByteChannel channel = Files.newByteChannel(path)) {
                            fontBuffer = loadFromChannel(channel);
                            System.out.println("Font loaded from system path: " + fallbackPath);
                            break;
                        } catch (Exception e) {
                            // Try next path
                        }
                    }
                }
            }

            // If still null, throw exception
            if (fontBuffer == null) {
                throw new IOException("Could not find or load a suitable font");
            }

            // Create bitmap buffer for the font atlas
            ByteBuffer bitmap = BufferUtils.createByteBuffer(BITMAP_WIDTH * BITMAP_HEIGHT);

            // Create char data buffer
            charData = STBTTBakedChar.malloc(NUM_CHARS);

            // Bake font bitmap
            int result = stbtt_BakeFontBitmap(
                    fontBuffer,
                    28.0f,          // Font height in pixels - increased size
                    bitmap,
                    BITMAP_WIDTH,
                    BITMAP_HEIGHT,
                    FIRST_CHAR,     // First character to bake
                    charData        // Character data buffer
            );

            if (result <= 0) {
                throw new IOException("Failed to bake font bitmap, result: " + result);
            }

            System.out.println("Font baked successfully, chars baked: " + result);

            // Create OpenGL texture for the font atlas
            fontTextureId = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, fontTextureId);

            // Set texture parameters - important for proper text rendering
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);

            // Upload texture data
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RED, BITMAP_WIDTH, BITMAP_HEIGHT,
                    0, GL_RED, GL_UNSIGNED_BYTE, bitmap);

            // Unbind texture
            glBindTexture(GL_TEXTURE_2D, 0);

            // Debug - save atlas to file if needed
            // saveAtlasToFile(bitmap, BITMAP_WIDTH, BITMAP_HEIGHT, "font_atlas.png");

            System.out.println("Font texture created with ID: " + fontTextureId);
        } catch (Exception e) {
            throw new IOException("Failed to load font: " + e.getMessage(), e);
        }
    }

    private ByteBuffer loadFromChannel(ReadableByteChannel channel) throws IOException {
        ByteBuffer buffer = BufferUtils.createByteBuffer(8 * 1024);

        int bytesRead;
        while ((bytesRead = channel.read(buffer)) != -1) {
            if (buffer.remaining() == 0) {
                // Grow buffer if needed
                ByteBuffer newBuffer = BufferUtils.createByteBuffer(buffer.capacity() * 2);
                buffer.flip();
                newBuffer.put(buffer);
                buffer = newBuffer;
            }
        }

        buffer.flip();
        return buffer;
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

        System.out.println("Text rendering buffers set up successfully");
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
        // Check if initialized properly
        if (!initialized) {
            System.err.println("Cannot render text - TextRenderer not initialized: " + initErrorMessage);
            return;
        }

        if (text == null || text.isEmpty()) {
            return;
        }

        try {
            // Bind our shader
            shader.bind();

            // Set color uniform
            shader.setUniform("textColor", color);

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

                // Vertex buffer for the quad (4 vertices, 5 floats per vertex)
                FloatBuffer vertices = stack.mallocFloat(4 * 5);

                // Render each character
                for (int i = 0; i < text.length(); i++) {
                    char c = text.charAt(i);

                    // Skip characters outside the baked range
                    if (c < FIRST_CHAR || c >= FIRST_CHAR + NUM_CHARS) {
                        continue;
                    }

                    // Reset vertex buffer position
                    vertices.clear();

                    // Get character quad
                    stbtt_GetBakedQuad(charData, BITMAP_WIDTH, BITMAP_HEIGHT,
                            c - FIRST_CHAR, xpos, ypos, q, true);

                    // Apply scale
                    float x0 = x + q.x0() * scale;
                    float y0 = y + q.y0() * scale;
                    float x1 = x + q.x1() * scale;
                    float y1 = y + q.y1() * scale;

                    // Add vertices to buffer (counter-clockwise order)
                    // Bottom-left
                    vertices.put(x0).put(y1).put(0.0f);
                    vertices.put(q.s0()).put(q.t1());

                    // Bottom-right
                    vertices.put(x1).put(y1).put(0.0f);
                    vertices.put(q.s1()).put(q.t1());

                    // Top-right
                    vertices.put(x1).put(y0).put(0.0f);
                    vertices.put(q.s1()).put(q.t0());

                    // Top-left
                    vertices.put(x0).put(y0).put(0.0f);
                    vertices.put(q.s0()).put(q.t0());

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

        } catch (Exception e) {
            System.err.println("Error rendering text: " + e.getMessage());
            e.printStackTrace();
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

    /**
     * Cleans up OpenGL resources.
     */
    public void cleanup() {
        // Only cleanup if initialized
        if (!initialized) {
            return;
        }

        System.out.println("Cleaning up TextRenderer resources");

        // Delete texture
        if (fontTextureId != 0) {
            glDeleteTextures(fontTextureId);
            fontTextureId = 0;
        }

        // Delete buffers and VAO
        if (vboId != 0) {
            glDeleteBuffers(vboId);
            vboId = 0;
        }

        if (vaoId != 0) {
            glDeleteVertexArrays(vaoId);
            vaoId = 0;
        }

        // Clean up shader
        if (shader != null) {
            shader.cleanup();
            shader = null;
        }

        // Free STB resources
        if (charData != null) {
            charData.free();
            charData = null;
        }
    }
}