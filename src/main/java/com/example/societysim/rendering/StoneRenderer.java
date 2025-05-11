package com.example.societysim.rendering;

import com.example.societysim.engine.Camera;
import com.example.societysim.objects.Stone;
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
 * Renders stones with different visual representations based on size.
 */
public class StoneRenderer {
    private ShaderProgram shader;
    private Camera camera;
    
    // Buffers and vertex arrays
    private int vaoId;
    private int vboId;
    private int eboId;
    
    // Constants for rendering
    private static final int VERTEX_SIZE = 9; // x, y, z, u, v, r, g, b, a
    private static final int MAX_STONES = 1000;
    private static final int VERTICES_PER_STONE = 4; // Simple quad for each stone
    private static final int INDICES_PER_STONE = 6; // 2 triangles per quad
    
    // Buffer for stone vertices
    private FloatBuffer vertexBuffer;
    
    // Stone colors
    private static final Vector4f STONE_COLOR = new Vector4f(0.6f, 0.6f, 0.6f, 1.0f);         // Gray
    private static final Vector4f SMALL_HIGHLIGHT = new Vector4f(0.7f, 0.7f, 0.7f, 1.0f);     // Light gray
    private static final Vector4f LARGE_SHADOW = new Vector4f(0.4f, 0.4f, 0.4f, 1.0f);        // Dark gray
    private static final Vector4f SELECTED_COLOR = new Vector4f(0.7f, 0.7f, 0.8f, 1.0f);      // Blue-ish
    
    /**
     * Creates a new stone renderer.
     *
     * @param camera the camera to use for transforms
     */
    public StoneRenderer(Camera camera) {
        this.camera = camera;
        init();
    }
    
    /**
     * Initializes the renderer, setting up shaders and buffers.
     */
    private void init() {
        try {
            // Create shader for stones
            shader = createStoneShader();
            
            // Create vertex array object
            vaoId = glGenVertexArrays();
            glBindVertexArray(vaoId);
            
            // Create vertex buffer object
            vboId = glGenBuffers();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            
            // Allocate buffer for maximum number of stones
            glBufferData(GL_ARRAY_BUFFER,
                    MAX_STONES * VERTICES_PER_STONE * VERTEX_SIZE * Float.BYTES,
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
            int[] indices = new int[MAX_STONES * INDICES_PER_STONE];
            for (int i = 0; i < MAX_STONES; i++) {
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
            vertexBuffer = BufferUtils.createFloatBuffer(MAX_STONES * VERTICES_PER_STONE * VERTEX_SIZE);
            
        } catch (Exception e) {
            System.err.println("Error initializing StoneRenderer: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Creates a shader for stone rendering.
     *
     * @return the created shader program
     * @throws Exception if shader creation fails
     */
    private ShaderProgram createStoneShader() throws Exception {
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
     * Renders a list of stones.
     *
     * @param stones the list of stones to render
     * @param selectedStone the currently selected stone, or null if none
     */
    public void render(List<Stone> stones, Stone selectedStone) {
        if (stones == null || stones.isEmpty()) return;
        
        // Bind shader and set uniforms
        shader.bind();
        shader.setUniform("transformMatrix", camera.getTransformMatrix());
        
        // Reset buffer position
        vertexBuffer.clear();
        
        // Fill buffer with stone data
        int stoneCount = 0;
        for (Stone stone : stones) {
            // Add vertices for this stone
            addStoneVertices(stone, stone.equals(selectedStone));
            
            stoneCount++;
            if (stoneCount >= MAX_STONES) break;
        }
        
        // Only proceed if we have stones to render
        if (stoneCount > 0) {
            // Prepare to upload data
            vertexBuffer.flip();
            
            // Bind VAO
            glBindVertexArray(vaoId);
            
            // Update vertex data for all stones
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            
            // Upload data to GPU
            glBufferSubData(GL_ARRAY_BUFFER, 0, vertexBuffer);
            
            // Draw stones
            glDrawElements(GL_TRIANGLES, stoneCount * INDICES_PER_STONE, GL_UNSIGNED_INT, 0);
            
            // Unbind
            glBindVertexArray(0);
        }
        
        // Unbind shader
        shader.unbind();
        
        // Render mining indicators for depleted stones
        for (Stone stone : stones) {
            if (!stone.isHarvestable()) {
                renderDepletion(stone);
            }
        }
    }
    
    /**
     * Adds vertices for a stone to the vertex buffer.
     *
     * @param stone the stone to render
     * @param isSelected whether the stone is selected
     */
    private void addStoneVertices(Stone stone, boolean isSelected) {
        float x = stone.getX();
        float y = stone.getY();
        float width = stone.getWidth();
        float height = stone.getHeight();
        
        // Get stone color based on size and selection state
        Vector4f stoneColor = stone.getStoneColor(isSelected);
        
        // Add subtle texture effect by adjusting colors slightly
        // Use noise or pattern-like adjustments for visual interest
        float topLeftShade = 1.05f;     // Lighter top-left
        float bottomRightShade = 0.95f; // Darker bottom-right
        
        // Top-left vertex (lighter)
        Vector4f tlColor = new Vector4f(
                stoneColor.x * topLeftShade,
                stoneColor.y * topLeftShade,
                stoneColor.z * topLeftShade,
                stoneColor.w
        );
        
        // Top-right vertex (medium)
        Vector4f trColor = new Vector4f(
                stoneColor.x,
                stoneColor.y,
                stoneColor.z,
                stoneColor.w
        );
        
        // Bottom-right vertex (darker)
        Vector4f brColor = new Vector4f(
                stoneColor.x * bottomRightShade,
                stoneColor.y * bottomRightShade,
                stoneColor.z * bottomRightShade,
                stoneColor.w
        );
        
        // Bottom-left vertex (medium)
        Vector4f blColor = new Vector4f(
                stoneColor.x,
                stoneColor.y,
                stoneColor.z,
                stoneColor.w
        );
        
        // Add the four vertices of the stone quad with varying colors for texture effect
        
        // Top-left
        addVertex(x, y, 0.0f, 0.0f, tlColor);
        
        // Top-right
        addVertex(x + width, y, 1.0f, 0.0f, trColor);
        
        // Bottom-right
        addVertex(x + width, y + height, 1.0f, 1.0f, brColor);
        
        // Bottom-left
        addVertex(x, y + height, 0.0f, 1.0f, blColor);
    }
    
    /**
     * Adds a vertex to the vertex buffer.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param u the u texture coordinate
     * @param v the v texture coordinate
     * @param color the color (RGBA)
     */
    private void addVertex(float x, float y, float u, float v, Vector4f color) {
        vertexBuffer.put(x).put(y).put(0.0f);         // Position
        vertexBuffer.put(u).put(v);                   // Texture coordinates
        vertexBuffer.put(color.x).put(color.y).put(color.z).put(color.w); // Color
    }
    
    /**
     * Renders depletion indicators for stone that are no longer harvestable.
     *
     * @param stone the depleted stone
     */
    private void renderDepletion(Stone stone) {
        // This could show cracks or other visual indicators that the stone is depleted
        // For simplicity, we'll just show a subtle outline
        
        float x = stone.getX();
        float y = stone.getY();
        float width = stone.getWidth();
        float height = stone.getHeight();
        
        // Create a subtle outline to indicate depletion
        Vector4f depletedColor = new Vector4f(0.4f, 0.4f, 0.4f, 0.5f); // Semi-transparent gray
        
        // Render simple outline
        RenderUtils.renderOutline(
                x, y, width, height,
                depletedColor, camera.getTransformMatrix(), 1.0f
        );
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