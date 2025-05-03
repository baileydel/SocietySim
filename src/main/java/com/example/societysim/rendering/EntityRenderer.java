package com.example.societysim.rendering;

import com.example.societysim.entity.Villager;
import com.example.societysim.engine.Camera;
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
        // allocate max but we’ll orphan only what we use each frame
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
            float s = v.getSize();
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
