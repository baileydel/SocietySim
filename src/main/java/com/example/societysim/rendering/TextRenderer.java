package com.example.societysim.rendering;

import org.joml.Matrix4f;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.glActiveTexture;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glVertexAttribPointer;
import static org.lwjgl.opengl.GL30.*;
import static org.lwjgl.stb.STBTruetype.stbtt_BakeFontBitmap;
import static org.lwjgl.stb.STBTruetype.stbtt_GetBakedQuad;

/**
 * Handles font loading and batched text rendering.
 */
public class TextRenderer {
    // Font atlas and char data
    private int fontTextureId;
    private STBTTBakedChar.Buffer charData;
    private ShaderProgram shader;

    // Projection matrix (set by caller)
    private Matrix4f projectionMatrix;

    // Font baking parameters
    private static final int BITMAP_WIDTH  = 512;
    private static final int BITMAP_HEIGHT = 512;
    private static final int FIRST_CHAR    = 32;
    private static final int NUM_CHARS     = 96;

    // Maximum glyphs in one batch
    private static final int MAX_GLYPHS = 256;

    // VAO/VBO
    private int vaoId;
    private int vboId;

    // Init flags
    private boolean initialized = false;
    private String initErrorMessage = null;

    public TextRenderer() {
        try {
            init();
            initialized = true;
        } catch (Exception e) {
            initErrorMessage = e.getMessage();
            e.printStackTrace();
        }
    }

    private void init() throws Exception {
        // 1) Compile shader
        shader = createTextShader();

        // 2) Load and bake font into texture atlas
        loadFont("C:\\Users\\Bailey\\Desktop\\SocietySim\\src\\main\\resources\\Roboto-Black.ttf");

        // 3) Setup VAO/VBO for batched quads
        setupTextRendering();
    }

    private ShaderProgram createTextShader() throws Exception {
        String vs =
                "#version 330 core\n" +
                        "layout(location=0) in vec3 position;\n" +
                        "layout(location=1) in vec2 texCoord;\n" +
                        "out vec2 fragTexCoord;\n" +
                        "uniform mat4 projectionMatrix;\n" +
                        "void main() {\n" +
                        "    gl_Position = projectionMatrix * vec4(position, 1.0);\n" +
                        "    fragTexCoord = texCoord;\n" +
                        "}\n";

        String fs =
                "#version 330 core\n" +
                        "in vec2 fragTexCoord;\n" +
                        "out vec4 outColor;\n" +
                        "uniform sampler2D fontTexture;\n" +
                        "uniform vec4 textColor;\n" +
                        "void main() {\n" +
                        "    float alpha = texture(fontTexture, fragTexCoord).r;\n" +
                        "    outColor = vec4(textColor.rgb, textColor.a * alpha);\n" +
                        "}\n";

        return new ShaderProgram(vs, fs);
    }

    private void loadFont(String fontPath) throws IOException {
        ByteBuffer fontBuffer = null;

        // Try resources
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(fontPath)) {
            if (is != null) {
                ReadableByteChannel rc = Channels.newChannel(is);
                fontBuffer = readAll(rc);
            }
        }

        // Try filesystem
        if (fontBuffer == null) {
            Path path = Paths.get(fontPath);
            if (Files.exists(path)) {
                fontBuffer = readAll(Files.newByteChannel(path));
            }
        }

        if (fontBuffer == null) {
            throw new IOException("Could not find font at: " + fontPath);
        }

        ByteBuffer bitmap = BufferUtils.createByteBuffer(BITMAP_WIDTH * BITMAP_HEIGHT);
        charData = STBTTBakedChar.malloc(NUM_CHARS);

        int result = stbtt_BakeFontBitmap(
                fontBuffer, 28,
                bitmap, BITMAP_WIDTH, BITMAP_HEIGHT,
                FIRST_CHAR, charData
        );
        if (result <= 0) {
            throw new IOException("Failed to bake font bitmap, result: " + result);
        }

        fontTextureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, fontTextureId);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RED,
                BITMAP_WIDTH, BITMAP_HEIGHT,
                0, GL_RED, GL_UNSIGNED_BYTE, bitmap
        );
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    private ByteBuffer readAll(ReadableByteChannel channel) throws IOException {
        ByteBuffer buf = BufferUtils.createByteBuffer(1 << 16);
        while (channel.read(buf) != -1) {
            if (!buf.hasRemaining()) {
                ByteBuffer nb = BufferUtils.createByteBuffer(buf.capacity() * 2);
                buf.flip();
                nb.put(buf);
                buf = nb;
            }
        }
        buf.flip();
        return buf;
    }

    private void setupTextRendering() {
        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);

        vboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboId);

        // Reserve space: MAX_GLYPHS × 6 verts/quad × 5 floats/vertex
        glBufferData(GL_ARRAY_BUFFER,
                MAX_GLYPHS * 6 * 5 * Float.BYTES,
                GL_DYNAMIC_DRAW
        );

        // position: vec3 (x,y,0), texCoord: vec2
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 5 * Float.BYTES, 0);
        glEnableVertexAttribArray(0);

        glVertexAttribPointer(1, 2, GL_FLOAT, false, 5 * Float.BYTES, 3 * Float.BYTES);
        glEnableVertexAttribArray(1);

        glBindVertexArray(0);
    }

    /**
     * Must be called by the caller (e.g. UIRenderer) whenever the projection changes.
     */
    public void setProjectionMatrix(Matrix4f projectionMatrix) {
        this.projectionMatrix = projectionMatrix;
    }

    /**
     * Renders a string in one batched draw.
     */
    public void renderText(String text, float startX, float startY, float scale, Vector4f color) {
        if (!initialized || text == null || text.isEmpty()) return;

        // each glyph → 6 verts × (x,y,z + u,v)
        FloatBuffer buf = BufferUtils.createFloatBuffer(text.length() * 6 * 5);

        try ( MemoryStack stack = MemoryStack.stackPush() ) {
            // pen positions (in “pixel” coords before scaling)
            FloatBuffer xpos = stack.floats(startX);
            FloatBuffer ypos = stack.floats(startY);
            STBTTAlignedQuad q = STBTTAlignedQuad.mallocStack(stack);

            for (char c : text.toCharArray()) {
                int ci = c - FIRST_CHAR;
                if (ci < 0 || ci >= NUM_CHARS) {
                    // you could manually bump xpos by a space advance here
                    continue;
                }

                // this updates xpos,ypos to next pen and fills q.x0,y0,x1,y1 in pixel units
                stbtt_GetBakedQuad(charData, BITMAP_WIDTH, BITMAP_HEIGHT, ci, xpos, ypos, q, true);

                // use the quad’s baked coords *directly*, then apply your scale
                float x0 = q.x0() * scale;
                float y0 = q.y0() * scale;
                float x1 = q.x1() * scale;
                float y1 = q.y1() * scale;

                float s0 = q.s0(), t0 = q.t0();
                float s1 = q.s1(), t1 = q.t1();

                // triangle 1
                buf.put(x0).put(y0).put(0f).put(s0).put(t0);
                buf.put(x1).put(y0).put(0f).put(s1).put(t0);
                buf.put(x1).put(y1).put(0f).put(s1).put(t1);

                // triangle 2
                buf.put(x0).put(y0).put(0f).put(s0).put(t0);
                buf.put(x1).put(y1).put(0f).put(s1).put(t1);
                buf.put(x0).put(y1).put(0f).put(s0).put(t1);
            }
        }

        buf.flip();

        // upload & draw exactly as before
        shader.bind();
        shader.setUniform("projectionMatrix", projectionMatrix);
        shader.setUniform("fontTexture", 0);
        shader.setUniform("textColor", color);

        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, fontTextureId);

        glBindVertexArray(vaoId);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        glBindBuffer(GL_ARRAY_BUFFER, vboId);
        // orphan old data, then upload
        glBufferData(GL_ARRAY_BUFFER, buf.capacity() * Float.BYTES, GL_DYNAMIC_DRAW);
        glBufferSubData(GL_ARRAY_BUFFER, 0, buf);

        // draw all glyphs
        glDrawArrays(GL_TRIANGLES, 0, buf.limit() / 5);

        // cleanup
        glBindVertexArray(0);
        shader.unbind();
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    /** Frees all GL resources. */
    public void cleanup() {
        if (!initialized) return;
        glDeleteTextures(fontTextureId);
        glDeleteBuffers(vboId);
        glDeleteVertexArrays(vaoId);
        shader.cleanup();
        charData.free();
    }
}
