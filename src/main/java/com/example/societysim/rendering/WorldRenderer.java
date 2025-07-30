package com.example.societysim.rendering;

import com.example.societysim.engine.Camera;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.*;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.glActiveTexture;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glDisableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glVertexAttribPointer;

/**
 * Unified renderer that handles rendering of all game objects.
 * Replaces the separate renderers for different object types.
 * Updated to track rendering statistics and implement frustum culling.
 */
public class WorldRenderer {
    private static final int MAX_BATCH_SIZE = 1000;
    private static final int VERTEX_SIZE = 9; // x,y,z, u,v, r,g,b,a

    // Main shader program
    private ShaderProgram shader;

    // Camera for transformations
    private Camera camera;

    // View frustum for culling
    private Frustum frustum;

    // Batch rendering for each object type
    private Map<IRenderable.RenderableType, BatchData> batchDataMap = new HashMap<>();

    // Selected objects
    private Set<IRenderable> selectedObjects = new HashSet<>();

    // Toggle for visualization features
    private boolean showPaths = true;
    private boolean showProgressBars = true;
    private boolean enableFrustumCulling = true;

    // Rendering statistics
    private int drawCallCount = 0;
    private int vertexCount = 0;
    private int triangleCount = 0;
    private int culledObjectCount = 0;
    private int totalObjectCount = 0;
    private Map<IRenderable.RenderableType, Integer> objectCounts = new HashMap<>();

    /**
     * Creates a new world renderer.
     *
     * @param camera the camera to use for transforms
     */
    public WorldRenderer(Camera camera) {
        this.camera = camera;
        this.frustum = new Frustum();

        // Don't initialize OpenGL resources yet - will be done on render thread
        this.shader = null;
        
        // Initialize batch data for each renderable type (no OpenGL calls)
        for (IRenderable.RenderableType type : IRenderable.RenderableType.values()) {
            batchDataMap.put(type, new BatchData());
        }
    }
    
    /**
     * Initializes OpenGL resources on the render thread.
     * Must be called after OpenGL context is created.
     */
    public void initializeOpenGLResources() {
        if (shader != null) {
            return;
        }
        
        try {
            // Initialize shader
            shader = createDefaultShader();

            // Initialize utility renderers
            RenderUtils.initLineRendering();
            RenderUtils.initRectangleRendering();
            
            System.out.println("WorldRenderer OpenGL resources initialized");

        } catch (Exception e) {
            System.err.println("Error initializing WorldRenderer OpenGL resources: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Creates the default shader for world rendering.
     *
     * @return the shader program
     * @throws Exception if shader creation fails
     */
    private ShaderProgram createDefaultShader() throws Exception {
        // Check OpenGL version and use appropriate shader version
        String glVersion = glGetString(GL_VERSION);
        System.out.println("OpenGL Version: " + glVersion);
        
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
                        "uniform sampler2D textureSampler;\n" +
                        "uniform int useTexture;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    if (useTexture == 1) {\n" +
                        "        vec4 texColor = texture2D(textureSampler, fragTexCoord);\n" +
                        "        gl_FragColor = texColor * fragColor;\n" +
                        "    } else {\n" +
                        "        gl_FragColor = fragColor;\n" +
                        "    }\n" +
                        "}\n";

        return new ShaderProgram(vertexShaderSource, fragmentShaderSource);
    }

    /**
     * Marks an object as selected.
     *
     * @param object the object to select
     */
    public void selectObject(IRenderable object) {
        if (object != null) {
            selectedObjects.add(object);
        }
    }

    /**
     * Unmarks an object as selected.
     *
     * @param object the object to unselect
     */
    public void unselectObject(IRenderable object) {
        if (object != null) {
            selectedObjects.remove(object);
        }
    }

    /**
     * Clears all selected objects.
     */
    public void clearSelection() {
        selectedObjects.clear();
    }

    /**
     * Sets whether to show path visualization.
     *
     * @param showPaths true to show paths, false to hide
     */
    public void setShowPaths(boolean showPaths) {
        this.showPaths = showPaths;
    }

    /**
     * Sets whether to show progress bar visualization.
     *
     * @param showProgressBars true to show progress bars, false to hide
     */
    public void setShowProgressBars(boolean showProgressBars) {
        this.showProgressBars = showProgressBars;
    }

    /**
     * Sets whether to enable frustum culling.
     *
     * @param enable true to enable culling, false to disable
     */
    public void setFrustumCulling(boolean enable) {
        this.enableFrustumCulling = enable;
    }

    /**
     * Gets whether frustum culling is enabled.
     *
     * @return true if frustum culling is enabled
     */
    public boolean isFrustumCullingEnabled() {
        return enableFrustumCulling;
    }

    /**
     * Gets whether path visualization is enabled.
     *
     * @return true if paths are shown
     */
    public boolean isShowingPaths() {
        return showPaths;
    }

    /**
     * Gets whether progress bar visualization is enabled.
     *
     * @return true if progress bars are shown
     */
    public boolean isShowingProgressBars() {
        return showProgressBars;
    }

    /**
     * Renders a list of renderable objects.
     * Also collects rendering statistics.
     *
     * @param renderables the list of objects to render
     */
    public void render(List<IRenderable> renderables) {
        if (renderables == null || renderables.isEmpty()) {
            return;
        }

        // Reset stats for this frame
        resetRenderingStatistics();
        totalObjectCount = renderables.size();

        // Update frustum for culling
        Matrix4f transformMatrix = camera.getTransformMatrix();
        frustum.update(transformMatrix);

        // Filter objects based on frustum culling
        List<IRenderable> visibleObjects = enableFrustumCulling
                ? cullObjects(renderables)
                : renderables;

        // Group visible objects by type for batched rendering
        Map<IRenderable.RenderableType, List<IRenderable>> groupedRenderables = new HashMap<>();
        for (IRenderable renderable : visibleObjects) {
            IRenderable.RenderableType type = renderable.getType();
            if (!groupedRenderables.containsKey(type)) {
                groupedRenderables.put(type, new ArrayList<>());
            }
            groupedRenderables.get(type).add(renderable);

            // Count objects by type for statistics
            objectCounts.put(type, objectCounts.getOrDefault(type, 0) + 1);
        }

        // Enable appropriate OpenGL states
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // Render each group separately
        for (Map.Entry<IRenderable.RenderableType, List<IRenderable>> entry : groupedRenderables.entrySet()) {
            renderBatch(entry.getKey(), entry.getValue());
        }

        // Render any custom renderable objects
        for (IRenderable renderable : visibleObjects) {
            boolean isSelected = selectedObjects.contains(renderable);
            renderable.customRender(this, isSelected);
        }
    }

    /**
     * Filters objects based on frustum culling.
     *
     * @param renderables the list of all objects
     * @return the list of visible objects
     */
    private List<IRenderable> cullObjects(List<IRenderable> renderables) {
        List<IRenderable> visibleObjects = new ArrayList<>();

        for (IRenderable renderable : renderables) {
            // Get object position and size
            float[] position = renderable.getPosition();
            float[] size = renderable.getSize();

            // Check if this object is inside the frustum
            boolean isVisible = frustum.rectInFrustum(
                    position[0], position[1], size[0], size[1]
            );

            // Special case: always render selected objects
            if (!isVisible && selectedObjects.contains(renderable)) {
                isVisible = true;
            }

            if (isVisible) {
                visibleObjects.add(renderable);
            } else {
                culledObjectCount++;
            }
        }

        return visibleObjects;
    }

    /**
     * Resets rendering statistics for a new frame.
     */
    private void resetRenderingStatistics() {
        drawCallCount = 0;
        vertexCount = 0;
        triangleCount = 0;
        culledObjectCount = 0;
        totalObjectCount = 0;
        objectCounts.clear();
    }

    /**
     * Gets the current rendering statistics.
     *
     * @return map of statistics
     */
    public Map<String, Object> getRenderingStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("drawCalls", drawCallCount);
        stats.put("vertices", vertexCount);
        stats.put("triangles", triangleCount);
        stats.put("culledObjects", culledObjectCount);
        stats.put("totalObjects", totalObjectCount);
        stats.put("visibleObjects", totalObjectCount - culledObjectCount);
        stats.put("objectCounts", new HashMap<>(objectCounts));
        return stats;
    }

    /**
     * Gets the number of draw calls made in the last frame.
     *
     * @return the draw call count
     */
    public int getDrawCallCount() {
        return drawCallCount;
    }

    /**
     * Gets the number of objects culled in the last frame.
     *
     * @return the culled object count
     */
    public int getCulledObjectCount() {
        return culledObjectCount;
    }

    /**
     * Gets the total number of objects processed in the last frame.
     *
     * @return the total object count
     */
    public int getTotalObjectCount() {
        return totalObjectCount;
    }

    /**
     * Gets the object counts by type.
     *
     * @return map of type to count
     */
    public Map<IRenderable.RenderableType, Integer> getObjectCounts() {
        return new HashMap<>(objectCounts);
    }

    /**
     * Renders a batch of objects of the same type.
     *
     * @param type the object type
     * @param objects the objects to render
     */
    private void renderBatch(IRenderable.RenderableType type, List<IRenderable> objects) {
        BatchData batchData = batchDataMap.get(type);

        // Check if shader is available before binding
        if (shader == null) {
            System.err.println("Warning: Shader is null, skipping batch rendering for type: " + type);
            return;
        }

        // Bind shader and set transform matrix
        shader.bind();
        shader.setUniform("transformMatrix", camera.getTransformMatrix());

        // Process objects in smaller batches to avoid buffer overflow
        int batchSize = 100; // Reduced batch size to prevent buffer overflows

        for (int batchStart = 0; batchStart < objects.size(); batchStart += batchSize) {
            int currentBatchSize = Math.min(batchSize, objects.size() - batchStart);

            // Create buffers sized appropriately for this batch
            // We need 4 vertices per quad (standard) and potentially more for complex objects
            // Using a conservative estimate of 8 vertices per object and 24 indices per object
            FloatBuffer vertexBuffer = BufferUtils.createFloatBuffer(currentBatchSize * 8 * VERTEX_SIZE);
            IntBuffer indexBuffer = BufferUtils.createIntBuffer(currentBatchSize * 24);

            int vertexCount = 0;
            int batchVertexCount = 0;
            int batchTriangleCount = 0;
            int batchEnd = batchStart + currentBatchSize;

            // Process each object in this batch
            for (int i = batchStart; i < batchEnd; i++) {
                IRenderable obj = objects.get(i);
                boolean isSelected = selectedObjects.contains(obj);

                // Get object data
                float[] vertices = obj.getVertices();
                int[] indices = obj.getIndices();
                Vector4f color = obj.getColor(isSelected);
                float[] position = obj.getPosition();

                // Skip if object has invalid data
                if (vertices == null || indices == null || vertices.length < 3) {
                    continue;
                }

                // Collect statistics
                int objVertexCount = vertices.length / 3;
                int objTriangleCount = indices.length / 3;
                this.vertexCount += objVertexCount;
                this.triangleCount += objTriangleCount;
                batchVertexCount += objVertexCount;
                batchTriangleCount += objTriangleCount;

                // Add vertices to buffer with error checking
                for (int v = 0; v < vertices.length; v += 3) {
                    if (vertexBuffer.remaining() < VERTEX_SIZE) {
                        // Not enough space in buffer - this shouldn't happen with proper sizing
                        System.err.println("Warning: Vertex buffer too small for batch rendering");
                        break;
                    }

                    // Position: apply object position
                    vertexBuffer.put(vertices[v] + position[0]);
                    vertexBuffer.put(vertices[v + 1] + position[1]);
                    vertexBuffer.put(vertices[v + 2] + position[2]);

                    // Tex coords (simple mapping)
                    vertexBuffer.put((float)v / vertices.length); // Simple UV coordinates
                    vertexBuffer.put((float)(v+1) / vertices.length);

                    // Color
                    vertexBuffer.put(color.x).put(color.y).put(color.z).put(color.w);
                }

                // Add indices to buffer (adjust for batching)
                int verticesPerObject = vertices.length / 3;
                for (int idx = 0; idx < indices.length; idx++) {
                    if (indexBuffer.remaining() < 1) {
                        // Not enough space in buffer
                        System.err.println("Warning: Index buffer too small for batch rendering");
                        break;
                    }
                    indexBuffer.put(indices[idx] + vertexCount);
                }

                vertexCount += verticesPerObject;
            }

            // Only proceed if we have data to render
            if (vertexCount > 0) {
                vertexBuffer.flip();
                indexBuffer.flip();

                // Submit batch
                submitBatch(batchData, vertexBuffer, indexBuffer, vertexCount, indexBuffer.limit());

                // Increment draw call count
                drawCallCount++;
            }
        }

        // Unbind shader
        if (shader != null) {
            shader.unbind();
        }
    }

    /**
     * Helper method to render a path between two points.
     * This creates a dashed line from start to end.
     *
     * @param startX start x-coordinate
     * @param startY start y-coordinate
     * @param endX end x-coordinate
     * @param endY end y-coordinate
     * @param color path color
     * @param lineWidth line width in pixels
     */
    public void renderPath(float startX, float startY, float endX, float endY, Vector4f color, float lineWidth) {
        if (!showPaths) return;

        RenderUtils.renderPath(
                startX, startY, endX, endY,
                color, camera.getTransformMatrix(), lineWidth, 10.0f, 5.0f
        );
    }

    /**
     * Helper method to render a circle outline.
     *
     * @param centerX center x-coordinate
     * @param centerY center y-coordinate
     * @param radius radius of the circle
     * @param segments number of segments
     * @param color circle color
     * @param lineWidth line width in pixels
     */
    public void renderCircle(float centerX, float centerY, float radius, int segments, Vector4f color, float lineWidth) {
        RenderUtils.renderCircle(
                centerX, centerY, radius, segments,
                color, camera.getTransformMatrix(), lineWidth
        );
    }

    /**
     * Helper method to render a rectangle using RenderUtils (no texture support).
     *
     * @param x left x-coordinate
     * @param y top y-coordinate
     * @param width width of the rectangle
     * @param height height of the rectangle
     * @param color rectangle color
     */
    public void renderRectangle(float x, float y, float width, float height, Vector4f color) {
        RenderUtils.renderRectangle(
                x, y, width, height,
                color, camera.getTransformMatrix()
        );
    }
    
    /**
     * Renders a textured rectangle using the main shader (supports textures).
     *
     * @param x left x-coordinate
     * @param y top y-coordinate
     * @param width width of the rectangle
     * @param height height of the rectangle
     * @param color rectangle color (used as tint)
     */
    public void renderTexturedRectangle(float x, float y, float width, float height, Vector4f color) {
        if (shader == null) {
            System.err.println("Warning: Main shader is null, cannot render textured rectangle");
            return;
        }
        
        // Shader is already bound with uniforms set in setTexture()
        // Only set the transform matrix
        shader.setUniform("transformMatrix", camera.getTransformMatrix());
        
        // Create vertex data for a textured quad
        FloatBuffer vertexBuffer = BufferUtils.createFloatBuffer(4 * VERTEX_SIZE);
        
        // Top-left
        vertexBuffer.put(x).put(y).put(0.0f);                    // Position
        vertexBuffer.put(0.0f).put(0.0f);                        // Texture coordinates
        vertexBuffer.put(color.x).put(color.y).put(color.z).put(color.w); // Color
        
        // Top-right
        vertexBuffer.put(x + width).put(y).put(0.0f);
        vertexBuffer.put(1.0f).put(0.0f);
        vertexBuffer.put(color.x).put(color.y).put(color.z).put(color.w);
        
        // Bottom-right
        vertexBuffer.put(x + width).put(y + height).put(0.0f);
        vertexBuffer.put(1.0f).put(1.0f);
        vertexBuffer.put(color.x).put(color.y).put(color.z).put(color.w);
        
        // Bottom-left
        vertexBuffer.put(x).put(y + height).put(0.0f);
        vertexBuffer.put(0.0f).put(1.0f);
        vertexBuffer.put(color.x).put(color.y).put(color.z).put(color.w);
        
        vertexBuffer.flip();
        
        // Create index buffer for two triangles
        IntBuffer indexBuffer = BufferUtils.createIntBuffer(6);
        indexBuffer.put(new int[]{0, 1, 2, 0, 2, 3});
        indexBuffer.flip();
        
        // Get or create temporary VBO/EBO for this operation
        BatchData tempBatch = batchDataMap.get(IRenderable.RenderableType.ENTITY);
        if (tempBatch == null) {
            tempBatch = new BatchData();
            batchDataMap.put(IRenderable.RenderableType.ENTITY, tempBatch);
        }
        
        // Direct rendering instead of using submitBatch to avoid interference
        int tempVbo = glGenBuffers();
        int tempEbo = glGenBuffers();
        
        // Upload vertex data
        glBindBuffer(GL_ARRAY_BUFFER, tempVbo);
        glBufferData(GL_ARRAY_BUFFER, vertexBuffer, GL_DYNAMIC_DRAW);
        
        // Set up vertex attributes manually
        glVertexAttribPointer(0, 3, GL_FLOAT, false, VERTEX_SIZE * Float.BYTES, 0); // Position
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(1, 2, GL_FLOAT, false, VERTEX_SIZE * Float.BYTES, 3 * Float.BYTES); // Tex coords
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(2, 4, GL_FLOAT, false, VERTEX_SIZE * Float.BYTES, 5 * Float.BYTES); // Color
        glEnableVertexAttribArray(2);
        
        // Upload index data
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, tempEbo);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indexBuffer, GL_DYNAMIC_DRAW);
        
        // Draw
        glDrawElements(GL_TRIANGLES, 6, GL_UNSIGNED_INT, 0);
        
        // Cleanup
        glDisableVertexAttribArray(0);
        glDisableVertexAttribArray(1);
        glDisableVertexAttribArray(2);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
        
        // Delete temporary buffers
        glDeleteBuffers(tempVbo);
        glDeleteBuffers(tempEbo);
        
        // Reset texture state for other objects
        shader.setUniform("useTexture", 0);
        
        shader.unbind();
    }


    /**
     * Submits a batch of vertices to the GPU and renders it.
     *
     * @param batchData the batch data for this type
     * @param vertexBuffer the vertex buffer
     * @param indexBuffer the index buffer
     * @param vertexCount the number of vertices
     * @param indexCount the number of indices
     */
    private void submitBatch(BatchData batchData, FloatBuffer vertexBuffer, IntBuffer indexBuffer,
                             int vertexCount, int indexCount) {
        // Initialize batch VBO/EBO if needed (no VAO for OpenGL 2.1 compatibility)
        if (batchData.vboId == 0) {
            batchData.vboId = glGenBuffers();
            batchData.eboId = glGenBuffers();
        }

        // Update VBO
        glBindBuffer(GL_ARRAY_BUFFER, batchData.vboId);
        glBufferData(GL_ARRAY_BUFFER, vertexBuffer, GL_DYNAMIC_DRAW);

        // Set up vertex attributes manually without VAO
        // Position attribute (x, y, z)
        glVertexAttribPointer(0, 3, GL_FLOAT, false, VERTEX_SIZE * Float.BYTES, 0);
        glEnableVertexAttribArray(0);

        // Texture coordinates attribute (u, v)
        glVertexAttribPointer(1, 2, GL_FLOAT, false, VERTEX_SIZE * Float.BYTES, 3 * Float.BYTES);
        glEnableVertexAttribArray(1);

        // Color attribute (r, g, b, a)
        glVertexAttribPointer(2, 4, GL_FLOAT, false, VERTEX_SIZE * Float.BYTES, 5 * Float.BYTES);
        glEnableVertexAttribArray(2);

        // Update EBO
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, batchData.eboId);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indexBuffer, GL_DYNAMIC_DRAW);

        // Draw elements
        glDrawElements(GL_TRIANGLES, indexCount, GL_UNSIGNED_INT, 0);

        // Clean up vertex attributes and buffers
        glDisableVertexAttribArray(0);
        glDisableVertexAttribArray(1);
        glDisableVertexAttribArray(2);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
    }

    /**
     * Helper method to render a line.
     *
     * @param x1 start x-coordinate
     * @param y1 start y-coordinate
     * @param x2 end x-coordinate
     * @param y2 end y-coordinate
     * @param color line color
     * @param lineWidth line width in pixels
     */
    public void renderLine(float x1, float y1, float x2, float y2, Vector4f color, float lineWidth) {
        RenderUtils.renderLine(x1, y1, x2, y2, color, camera.getTransformMatrix(), lineWidth);
    }

    /**
     * Helper method to render an outline.
     *
     * @param x left x-coordinate
     * @param y top y-coordinate
     * @param width width of the rectangle
     * @param height height of the rectangle
     * @param color outline color
     * @param lineWidth line width in pixels
     */
    public void renderOutline(float x, float y, float width, float height, Vector4f color, float lineWidth) {
        RenderUtils.renderOutline(x, y, width, height, color, camera.getTransformMatrix(), lineWidth);
    }

    /**
     * Helper method to render a progress bar.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param width the width
     * @param height the height
     * @param progress the progress (0-1)
     * @param bgColor the background color
     * @param fillColor the fill color
     */
    public void renderProgressBar(float x, float y, float width, float height,
                                  float progress, Vector4f bgColor, Vector4f fillColor) {
        if (!showProgressBars) return;

        RenderUtils.renderProgressBar(
                x, y, width, height,
                progress, bgColor, fillColor,
                camera.getTransformMatrix()
        );
    }

    /**
     * Helper method to render a filled circle.
     *
     * @param centerX center x-coordinate
     * @param centerY center y-coordinate
     * @param radius radius of the circle
     * @param segments number of segments
     * @param color circle color
     */
    public void renderFilledCircle(float centerX, float centerY, float radius, int segments, Vector4f color) {
        RenderUtils.renderFilledCircle(
                centerX, centerY, radius, segments,
                color, camera.getTransformMatrix()
        );
    }
    
    /**
     * Enables texture rendering for the current shader.
     *
     * @param texture the texture to bind, or null to disable texturing
     */
    public void setTexture(Texture texture) {
        if (shader == null) return;
        
        // Bind shader before setting uniforms
        shader.bind();
        
        if (texture != null && texture.isLoaded()) {
            // Ensure we're using texture unit 0
            glActiveTexture(GL_TEXTURE0);
            texture.bind();
            
            shader.setUniform("useTexture", 1);
            shader.setUniform("textureSampler", 0); // Use texture unit 0
        } else {
            Texture.unbind();
            shader.setUniform("useTexture", 0);
        }
    }
    
    /**
     * Disables texture rendering.
     */
    public void disableTexture() {
        if (shader == null) return;
        
        Texture.unbind();
        shader.setUniform("useTexture", 0);
    }

    /**
     * Cleans up OpenGL resources.
     */
    public void cleanup() {
        if (shader != null) {
            shader.cleanup();
        }

        // Clean up batch data (no VAO cleanup needed for OpenGL 2.1 compatibility)
        for (BatchData batchData : batchDataMap.values()) {
            if (batchData.vboId != 0) {
                glDeleteBuffers(batchData.vboId);
                glDeleteBuffers(batchData.eboId);
            }
        }

        RenderUtils.cleanup();
    }

    /**
     * Gets the camera instance for external access to transform matrix.
     * @return the camera
     */
    public Camera getCamera() {
        return camera;
    }

    /**
     * Helper class to store batch rendering data for each object type.
     */
    private static class BatchData {
        int vboId = 0;
        int eboId = 0;
    }
}