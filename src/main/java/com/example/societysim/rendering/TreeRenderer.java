package com.example.societysim.rendering;

import com.example.societysim.objects.Tree;
import com.example.societysim.engine.Camera;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.util.List;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Renders trees with different visual representations based on growth stage.
 */
public class TreeRenderer {
    private ShaderProgram shader;
    private Camera camera;
    
    // Buffers and vertex arrays
    private int vaoId;
    private int vboId;
    private int eboId;
    
    // Constants for rendering
    private static final int VERTEX_SIZE = 9; // x, y, z, u, v, r, g, b, a
    private static final int MAX_TREES = 1000;
    private static final int VERTICES_PER_TREE = 8; // Trunk (4) + Canopy (4)
    private static final int INDICES_PER_TREE = 12; // 2 quads, 2 triangles each
    
    // Buffer for tree vertices
    private FloatBuffer vertexBuffer;
    
    // Tree colors
    private static final Vector4f TRUNK_COLOR = new Vector4f(0.55f, 0.27f, 0.07f, 1.0f); // Brown
    private static final Vector4f SAPLING_COLOR = new Vector4f(0.5f, 0.8f, 0.2f, 1.0f);  // Light green
    private static final Vector4f YOUNG_COLOR = new Vector4f(0.2f, 0.6f, 0.1f, 1.0f);    // Medium green
    private static final Vector4f MATURE_COLOR = new Vector4f(0.1f, 0.5f, 0.0f, 1.0f);   // Dark green
    private static final Vector4f OLD_COLOR = new Vector4f(0.15f, 0.4f, 0.05f, 1.0f);    // Darker green
    
    // Fruit color
    private static final Vector4f FRUIT_COLOR = new Vector4f(1.0f, 0.0f, 0.0f, 1.0f);    // Red
    
    /**
     * Creates a new tree renderer.
     *
     * @param camera the camera to use for transforms
     */
    public TreeRenderer(Camera camera) {
        this.camera = camera;
        init();
    }
    
    /**
     * Initializes the renderer, setting up shaders and buffers.
     */
    private void init() {
        try {
            // Create shader for trees
            shader = createTreeShader();
            
            // Create vertex array object
            vaoId = glGenVertexArrays();
            glBindVertexArray(vaoId);
            
            // Create vertex buffer object
            vboId = glGenBuffers();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            
            // Allocate buffer for maximum number of trees
            glBufferData(GL_ARRAY_BUFFER,
                    MAX_TREES * VERTICES_PER_TREE * VERTEX_SIZE * Float.BYTES,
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
            int[] indices = new int[MAX_TREES * INDICES_PER_TREE];
            for (int i = 0; i < MAX_TREES; i++) {
                // Trunk quad (first 4 vertices)
                // First triangle
                indices[i * 12 + 0] = i * 8 + 0;
                indices[i * 12 + 1] = i * 8 + 1;
                indices[i * 12 + 2] = i * 8 + 2;
                // Second triangle
                indices[i * 12 + 3] = i * 8 + 0;
                indices[i * 12 + 4] = i * 8 + 2;
                indices[i * 12 + 5] = i * 8 + 3;
                
                // Canopy quad (next 4 vertices)
                // First triangle
                indices[i * 12 + 6] = i * 8 + 4;
                indices[i * 12 + 7] = i * 8 + 5;
                indices[i * 12 + 8] = i * 8 + 6;
                // Second triangle
                indices[i * 12 + 9] = i * 8 + 4;
                indices[i * 12 + 10] = i * 8 + 6;
                indices[i * 12 + 11] = i * 8 + 7;
            }
            
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, indices, GL_STATIC_DRAW);
            
            // Unbind VAO
            glBindVertexArray(0);
            
            // Initialize buffer for vertex data
            vertexBuffer = BufferUtils.createFloatBuffer(MAX_TREES * VERTICES_PER_TREE * VERTEX_SIZE);
            
        } catch (Exception e) {
            System.err.println("Error initializing TreeRenderer: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Creates a shader for tree rendering.
     *
     * @return the created shader program
     * @throws Exception if shader creation fails
     */
    private ShaderProgram createTreeShader() throws Exception {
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
     * Renders a list of trees.
     *
     * @param trees the list of trees to render
     * @param selectedTree the currently selected tree, or null if none
     */
    public void render(List<Tree> trees, Tree selectedTree) {
        if (trees == null || trees.isEmpty()) return;
        
        // Bind shader and set uniforms
        shader.bind();
        shader.setUniform("transformMatrix", camera.getTransformMatrix());
        
        // Reset buffer position
        vertexBuffer.clear();
        
        // Fill buffer with tree data
        int treeCount = 0;
        for (Tree tree : trees) {
            // Add vertices for this tree
            addTreeVertices(tree, tree.equals(selectedTree));
            
            treeCount++;
            if (treeCount >= MAX_TREES) break;
        }
        
        // Only proceed if we have trees to render
        if (treeCount > 0) {
            // Prepare to upload data
            vertexBuffer.flip();
            
            // Bind VAO
            glBindVertexArray(vaoId);
            
            // Update vertex data for all trees
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            
            // Upload data to GPU
            glBufferSubData(GL_ARRAY_BUFFER, 0, vertexBuffer);
            
            // Draw trees
            glDrawElements(GL_TRIANGLES, treeCount * INDICES_PER_TREE, GL_UNSIGNED_INT, 0);
            
            // Unbind
            glBindVertexArray(0);
        }
        
        // Unbind shader
        shader.unbind();
        
        // Render fruit indicators for mature trees
        for (Tree tree : trees) {
            if (tree.getFruitCount() > 0) {
                renderFruitIndicators(tree, tree.equals(selectedTree));
            }
        }
    }
    
    /**
     * Adds vertices for a tree to the vertex buffer.
     *
     * @param tree the tree to render
     * @param isSelected whether the tree is selected
     */
    private void addTreeVertices(Tree tree, boolean isSelected) {
        float x = tree.getX();
        float y = tree.getY();
        float width = tree.getWidth();
        float height = tree.getHeight();
        
        // Determine tree appearance based on growth stage
        Vector4f canopyColor;
        float trunkWidth, trunkHeight, canopyWidth, canopyHeight;
        
        switch (tree.getGrowthStage()) {
            case SAPLING:
                canopyColor = SAPLING_COLOR;
                trunkWidth = width * 0.2f;
                trunkHeight = height * 0.7f;
                canopyWidth = width;
                canopyHeight = height * 0.5f;
                break;
            case YOUNG:
                canopyColor = YOUNG_COLOR;
                trunkWidth = width * 0.25f;
                trunkHeight = height * 0.6f;
                canopyWidth = width;
                canopyHeight = height * 0.6f;
                break;
            case MATURE:
                canopyColor = MATURE_COLOR;
                trunkWidth = width * 0.2f;
                trunkHeight = height * 0.4f;
                canopyWidth = width;
                canopyHeight = height * 0.7f;
                break;
            case OLD:
                canopyColor = OLD_COLOR;
                trunkWidth = width * 0.3f;
                trunkHeight = height * 0.5f;
                canopyWidth = width * 0.9f;
                canopyHeight = height * 0.6f;
                break;
            default:
                canopyColor = YOUNG_COLOR;
                trunkWidth = width * 0.25f;
                trunkHeight = height * 0.6f;
                canopyWidth = width;
                canopyHeight = height * 0.6f;
        }
        
        // Highlight if selected
        if (isSelected) {
            canopyColor = new Vector4f(canopyColor.x + 0.2f, canopyColor.y + 0.2f, canopyColor.z + 0.2f, canopyColor.w);
        }
        
        // Calculate positions
        float trunkX = x + (width - trunkWidth) / 2;
        float trunkY = y + height - trunkHeight;
        float canopyX = x + (width - canopyWidth) / 2;
        float canopyY = y;
        
        // Add trunk vertices (brown rectangle)
        // Top-left
        addVertex(trunkX, trunkY, 0.0f, 0.0f, TRUNK_COLOR);
        // Top-right
        addVertex(trunkX + trunkWidth, trunkY, 1.0f, 0.0f, TRUNK_COLOR);
        // Bottom-right
        addVertex(trunkX + trunkWidth, trunkY + trunkHeight, 1.0f, 1.0f, TRUNK_COLOR);
        // Bottom-left
        addVertex(trunkX, trunkY + trunkHeight, 0.0f, 1.0f, TRUNK_COLOR);
        
        // Add canopy vertices (green blob)
        // Top-left
        addVertex(canopyX, canopyY, 0.0f, 0.0f, canopyColor);
        // Top-right
        addVertex(canopyX + canopyWidth, canopyY, 1.0f, 0.0f, canopyColor);
        // Bottom-right
        addVertex(canopyX + canopyWidth, canopyY + canopyHeight, 1.0f, 1.0f, canopyColor);
        // Bottom-left
        addVertex(canopyX, canopyY + canopyHeight, 0.0f, 1.0f, canopyColor);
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
     * Renders fruit indicators for a tree.
     *
     * @param tree the tree to render fruit indicators for
     * @param isSelected whether the tree is selected
     */
    private void renderFruitIndicators(Tree tree, boolean isSelected) {
        // Only render fruits for mature or old trees
        if (tree.getGrowthStage() != Tree.GrowthStage.MATURE && 
            tree.getGrowthStage() != Tree.GrowthStage.OLD) {
            return;
        }
        
        int fruitCount = tree.getFruitCount();
        if (fruitCount <= 0) return;
        
        float x = tree.getX();
        float y = tree.getY();
        float width = tree.getWidth();
        float height = tree.getHeight();
        
        // Make the selected tree's fruits more noticeable
        float fruitSize = isSelected ? 6.0f : 4.0f;
        
        // Draw a simple fruit indicator - small red circles
        // Distribute evenly across the tree canopy
        for (int i = 0; i < fruitCount; i++) {
            float fruitX = x + width * (0.3f + (0.5f * i / Math.max(1, fruitCount - 1)));
            float fruitY = y + height * 0.3f;
            
            // Render a small red circle for each fruit
            RenderUtils.renderFilledCircle(
                    fruitX, fruitY, fruitSize, 8,
                    FRUIT_COLOR, camera.getTransformMatrix()
            );
        }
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