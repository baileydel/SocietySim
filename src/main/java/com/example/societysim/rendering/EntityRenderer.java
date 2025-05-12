package com.example.societysim.rendering;

import com.example.societysim.entity.Villager;
import com.example.societysim.engine.Camera;
import com.example.societysim.tasks.Task;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.util.List;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;
import static org.lwjgl.opengl.GL31C.glDrawElementsInstanced;
import static org.lwjgl.opengl.GL33.glVertexAttribDivisor;

public class EntityRenderer {
    private static final int MAX_ENTITIES    = 100_000;
    private static final int INSTANCE_SIZE   = 2 + 2 + 4;   // pos.xy + size.xy + color.rgba
    private static final int VERTEX_SIZE     = 2;           // mesh: x,y
    private static final int QUAD_VERTICES   = 4;
    private static final int QUAD_INDICES    = 6;

    private final Camera camera;
    private final ShaderProgram shader;

    private final int vaoId;
    private final int quadVboId;
    private final int instanceVboId;
    private final int eboId;

    // CPU‐side staging buffer
    private final FloatBuffer instanceBuffer =
            BufferUtils.createFloatBuffer(MAX_ENTITIES * INSTANCE_SIZE);

    // Progress bar settings
    private static final float PROGRESS_BAR_HEIGHT = 3.0f;
    private static final float PROGRESS_BAR_Y_OFFSET = 2.0f;
    private static final Vector4f PROGRESS_BAR_BG_COLOR = new Vector4f(0.5f, 0.5f, 0.5f, 0.8f);
    private static final Vector4f PROGRESS_BAR_FILL_COLOR = new Vector4f(0.0f, 0.8f, 0.0f, 0.8f);

    // Path rendering toggle
    private boolean showPaths = true;
    private boolean showProgressBars = true;

    public EntityRenderer(Camera camera) throws Exception {
        this.camera = camera;
        this.shader = createInstancedShader();

        // === 1) Build mesh VAO ===
        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);

        // a) Quad mesh VBO (static)
        float[] quadVerts = {
                0f, 0f,
                1f, 0f,
                1f, 1f,
                0f, 1f
        };
        quadVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, quadVboId);
        glBufferData(GL_ARRAY_BUFFER, quadVerts, GL_STATIC_DRAW);

        // attribute 0 → mesh position
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 2, GL_FLOAT, false, VERTEX_SIZE * Float.BYTES, 0);

        // b) Instance VBO (dynamic)
        instanceVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, instanceVboId);
        // allocate max but we'll orphan only what we use each frame
        glBufferData(GL_ARRAY_BUFFER,
                (long)MAX_ENTITIES * INSTANCE_SIZE * Float.BYTES,
                GL_DYNAMIC_DRAW
        );

        // attribute 1 → instance position.xy
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1, 2, GL_FLOAT, false, INSTANCE_SIZE * Float.BYTES, 0);
        glVertexAttribDivisor(1, 1);

        // attribute 2 → instance size.xy
        glEnableVertexAttribArray(2);
        glVertexAttribPointer(2, 2, GL_FLOAT, false, INSTANCE_SIZE * Float.BYTES, 2 * Float.BYTES);
        glVertexAttribDivisor(2, 1);

        // attribute 3 → instance color.rgba
        glEnableVertexAttribArray(3);
        glVertexAttribPointer(3, 4, GL_FLOAT, false, INSTANCE_SIZE * Float.BYTES, 4 * Float.BYTES);
        glVertexAttribDivisor(3, 1);

        // c) EBO for the quad indices (shared by all instances)
        int[] quadIndices = {0,1,2, 0,2,3};
        eboId = glGenBuffers();
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboId);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, quadIndices, GL_STATIC_DRAW);

        // Unbind VAO
        glBindVertexArray(0);

        // Initialize rectangle rendering for progress bars
        try {
            RenderUtils.initRectangleRendering();
        } catch (Exception e) {
            System.err.println("Failed to initialize rectangle rendering: " + e.getMessage());
        }
    }

    private ShaderProgram createInstancedShader() throws Exception {
        String vertexSource =
                "#version 330 core\n" +
                        "layout(location=0) in vec2 meshPos;\n" +
                        "layout(location=1) in vec2 instPos;\n" +
                        "layout(location=2) in vec2 instSize;\n" +
                        "layout(location=3) in vec4 instColor;\n" +
                        "uniform mat4 transformMatrix;\n" +
                        "out vec4 vColor;\n" +
                        "void main() {\n" +
                        "  vec2 pos = meshPos * instSize + instPos;\n" +
                        "  gl_Position = transformMatrix * vec4(pos, 0.0, 1.0);\n" +
                        "  vColor = instColor;\n" +
                        "}\n";

        String fragmentSource =
                "#version 330 core\n" +
                        "in vec4 vColor;\n" +
                        "out vec4 color;\n" +
                        "void main() {\n" +
                        "  color = vColor;\n" +
                        "}\n";

        return new ShaderProgram(vertexSource, fragmentSource);
    }

    /**
     * Sets whether to show movement paths.
     * This should be controlled by the GameApp.
     *
     * @param showPaths true to show paths, false to hide them
     */
    public void setShowPaths(boolean showPaths) {
        this.showPaths = showPaths;
    }

    /**
     * Sets whether to show progress bars.
     * This should be controlled by the GameApp.
     *
     * @param showProgressBars true to show progress bars, false to hide them
     */
    public void setShowProgressBars(boolean showProgressBars) {
        this.showProgressBars = showProgressBars;
    }

    /**
     * Render all alive villagers in one instanced call, streaming only what we need.
     */
    public void render(List<Villager> villagers, Villager selected) {
        if (villagers.isEmpty()) return;

        // 1) Build the instance buffer
        instanceBuffer.clear();
        int count = 0;
        for (Villager v : villagers) {
            if (!v.isAlive()) continue;
            float x = v.getX(), y = v.getY();
            float s = v.getSizeF();
            Vector4f c = (v.equals(selected))
                    ? new Vector4f(0f,1f,1f,1f)
                    : new Vector4f(1f,1f,1f,1f);

            // pack: pos.xy, size.xy, color.rgba
            instanceBuffer
                    .put(x).put(y)
                    .put(s).put(s)
                    .put(c.x).put(c.y).put(c.z).put(c.w);

            if (++count >= MAX_ENTITIES) break;
        }
        instanceBuffer.flip();
        if (count == 0) return;

        // 2) Orphan & upload just the used bytes
        int bytesUsed = count * INSTANCE_SIZE * Float.BYTES;
        glBindBuffer(GL_ARRAY_BUFFER, instanceVboId);
        // orphan
        glBufferData(GL_ARRAY_BUFFER, bytesUsed, GL_DYNAMIC_DRAW);
        // upload
        glBufferSubData(GL_ARRAY_BUFFER, 0, instanceBuffer);

        // 3) Draw all instances
        shader.bind();
        shader.setUniform("transformMatrix", camera.getTransformMatrix());

        glBindVertexArray(vaoId);
        glDrawElementsInstanced(GL_TRIANGLES, QUAD_INDICES, GL_UNSIGNED_INT, 0, count);
        glBindVertexArray(0);

        shader.unbind();

        // 4) Render paths and tasks for villagers
        for (Villager villager : villagers) {
            if (!villager.isAlive()) continue;

            // Render movement path if enabled
            if (showPaths) {
                renderVillagerPath(villager, villager.equals(selected));
            }

            // Get the villager's current task (prioritizing brain task over legacy task)
            Task currentTask = villager.getBrain().getCurrentTask();
            if (currentTask == null) {
                currentTask = villager.getTask();
            }

            if (currentTask != null && !currentTask.isComplete()) {
                // Render task progress bar if enabled
                if (showProgressBars) {
                    renderTaskProgressBar(villager, currentTask, villager.equals(selected));
                }

                // Render path to required location if enabled
                if (showPaths && currentTask.hasRequiredLocation() && !currentTask.isAtRequiredLocation(villager)) {
                    renderTaskLocationPath(villager, currentTask, villager.equals(selected));
                }
            }
        }
    }

    /**
     * Renders a progress bar for a villager's current task.
     *
     * @param villager the villager performing the task
     * @param task the task being performed
     * @param isSelected whether the villager is currently selected
     */
    private void renderTaskProgressBar(Villager villager, Task task, boolean isSelected) {
        float progress = (float) task.getProgressFraction();

        // Position the progress bar above the villager
        float x = villager.getX();
        float y = villager.getY() - PROGRESS_BAR_HEIGHT - PROGRESS_BAR_Y_OFFSET;
        float width = villager.getSizeF();

        // Get villager's custom progress bar colors if available, otherwise use defaults
        Vector4f bgColor = PROGRESS_BAR_BG_COLOR;
        Vector4f fillColor = PROGRESS_BAR_FILL_COLOR;

        // If the villager has custom progress bar colors, use those
        if (villager.getProgressBarBgColor() != null) {
            bgColor = villager.getProgressBarBgColor();
        }
        if (villager.getProgressBarFillColor() != null) {
            fillColor = villager.getProgressBarFillColor();
        }

        // Make progress bar stand out more if selected
        if (isSelected) {
            fillColor = new Vector4f(0.0f, 1.0f, 1.0f, 0.9f); // Cyan
        }

        // Render the progress bar
        RenderUtils.renderProgressBar(
                x, y, width, PROGRESS_BAR_HEIGHT,
                progress, bgColor, fillColor,
                camera.getTransformMatrix()
        );
    }

    /**
     * Renders the path from a villager to its current movement target.
     *
     * @param villager the villager
     * @param isSelected whether the villager is selected
     */
    private void renderVillagerPath(Villager villager, boolean isSelected) {
        // Only render movement path if villager is moving and no task path is being shown
        Task currentTask = villager.getBrain().getCurrentTask();
        if (currentTask == null) {
            currentTask = villager.getTask();
        }

        // Skip if there's a locational task (that path takes precedence)
        if (currentTask != null && currentTask.hasRequiredLocation() && !currentTask.isAtRequiredLocation(villager)) {
            return;
        }

        // Calculate current distance to target
        float startX = villager.getX() + villager.getSizeF() / 2;
        float startY = villager.getY() + villager.getSizeF() / 2;
        float targetX = villager.getTargetX();
        float targetY = villager.getTargetY();
        float distance = (float) Math.hypot(targetX - startX, targetY - startY);

        // Only render path if target is far enough away
        if (distance > villager.getSizeF() * 2) {
            // Determine path color - brighter if selected
            Vector4f pathColor = isSelected
                    ? new Vector4f(0.0f, 1.0f, 1.0f, 0.6f)  // Cyan for selected
                    : new Vector4f(0.6f, 0.6f, 0.6f, 0.4f); // Light gray for others

            // Draw dashed path line
            RenderUtils.renderPath(
                    startX, startY, targetX, targetY,
                    pathColor, camera.getTransformMatrix(), 1.5f, 10.0f, 5.0f
            );

            // Draw filled circle at destination
            float circleRadius = isSelected ? 6.0f : 4.0f;
            RenderUtils.renderFilledCircle(
                    targetX, targetY, circleRadius, 12,
                    pathColor, camera.getTransformMatrix()
            );
        }
    }


    /**
     * Renders the path from a villager to its required task location.
     *
     * @param villager the villager
     * @param task the task with a required location
     * @param isSelected whether the villager is selected
     */
    private void renderTaskLocationPath(Villager villager, Task task, boolean isSelected) {
        if (task.hasRequiredLocation() && !task.isAtRequiredLocation(villager)) {
            // Get the position of the required building from the task
            if (task instanceof com.example.societysim.tasks.LocationalTask) {
                com.example.societysim.tasks.LocationalTask locTask =
                        (com.example.societysim.tasks.LocationalTask) task;

                // Get building location
                com.example.societysim.buildings.Building building = locTask.getRequiredBuilding();

                // Calculate building center
                float buildingCenterX = building.getX() + building.getWidth() / 2;
                float buildingCenterY = building.getY() + building.getHeight() / 2;

                // Calculate villager center
                float villagerCenterX = villager.getX() + villager.getSizeF() / 2;
                float villagerCenterY = villager.getY() + villager.getSizeF() / 2;

                // Determine path color - task paths are yellow/gold
                Vector4f pathColor = isSelected
                        ? new Vector4f(1.0f, 0.84f, 0.0f, 0.8f)  // Gold for selected
                        : new Vector4f(1.0f, 0.84f, 0.0f, 0.5f); // Lighter gold for others

                // Draw dashed path line
                RenderUtils.renderPath(
                        villagerCenterX, villagerCenterY,
                        buildingCenterX, buildingCenterY,
                        pathColor, camera.getTransformMatrix(), 2.0f, 10.0f, 5.0f
                );

                // Draw filled circle at destination (larger for task paths)
                float circleRadius = isSelected ? 8.0f : 6.0f;
                RenderUtils.renderFilledCircle(
                        buildingCenterX, buildingCenterY, circleRadius, 12,
                        pathColor, camera.getTransformMatrix()
                );
            }
        }
    }

    /** Cleans up GL resources. */
    public void cleanup() {
        glDeleteBuffers(quadVboId);
        glDeleteBuffers(instanceVboId);
        glDeleteBuffers(eboId);
        glDeleteVertexArrays(vaoId);
        shader.cleanup();
    }
}