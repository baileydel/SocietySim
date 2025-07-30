package com.example.societysim.rendering;

import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL20.*;

/**
 * Manages OpenGL shader programs, compilation, and uniform setting.
 */
public class ShaderProgram {
    private final int programId;
    private int vertexShaderId;
    private int fragmentShaderId;

    // Cache for uniform locations
    private final Map<String, Integer> uniformLocations = new HashMap<>();

    /**
     * Creates a new shader program with vertex and fragment shaders.
     *
     * @param vertexShaderSource the vertex shader source code
     * @param fragmentShaderSource the fragment shader source code
     * @throws Exception if shader compilation or linking fails
     */
    public ShaderProgram(String vertexShaderSource, String fragmentShaderSource) throws Exception {
        // check to see if the current thread is main thread

        if (Thread.currentThread().getName().equals("main")) {
            throw new Exception("ShaderProgram cannot be created on the main thread");
        }

        programId = glCreateProgram();

        if (programId == 0) {
            throw new Exception("Could not create shader program");
        }

        // Create and compile vertex shader
        vertexShaderId = createShader(vertexShaderSource, GL_VERTEX_SHADER);

        // Create and compile fragment shader
        fragmentShaderId = createShader(fragmentShaderSource, GL_FRAGMENT_SHADER);

        // Link program
        link();
    }

    /**
     * Creates and compiles a shader.
     *
     * @param shaderSource the shader source code
     * @param shaderType the shader type (GL_VERTEX_SHADER or GL_FRAGMENT_SHADER)
     * @return the shader ID
     * @throws Exception if compilation fails
     */
    private int createShader(String shaderSource, int shaderType) throws Exception {
        int shaderId = glCreateShader(shaderType);

        if (shaderId == 0) {
            throw new Exception("Error creating shader. Type: " + shaderType);
        }

        // Compile shader
        glShaderSource(shaderId, shaderSource);
        glCompileShader(shaderId);

        // Check for compilation errors
        if (glGetShaderi(shaderId, GL_COMPILE_STATUS) == 0) {
            String errorLog = glGetShaderInfoLog(shaderId);
            glDeleteShader(shaderId);
            throw new Exception("Error compiling shader: " + errorLog);
        }

        // Attach shader to program
        glAttachShader(programId, shaderId);

        return shaderId;
    }

    /**
     * Links the shader program.
     *
     * @throws Exception if linking fails
     */
    private void link() throws Exception {
        // Bind attribute locations before linking (required for OpenGL 2.1 compatibility)
        glBindAttribLocation(programId, 0, "position");
        glBindAttribLocation(programId, 1, "texCoord");
        glBindAttribLocation(programId, 2, "color");
        
        glLinkProgram(programId);

        if (glGetProgrami(programId, GL_LINK_STATUS) == 0) {
            String errorLog = glGetProgramInfoLog(programId);
            throw new Exception("Error linking shader program: " + errorLog);
        }

        // Detach shaders after linking
        glDetachShader(programId, vertexShaderId);
        glDetachShader(programId, fragmentShaderId);

        // Delete the shader objects (we don't need them anymore)
        glDeleteShader(vertexShaderId);
        glDeleteShader(fragmentShaderId);
    }

    /**
     * Binds (activates) this shader program.
     */
    public void bind() {
        glUseProgram(programId);
    }

    /**
     * Unbinds (deactivates) the current shader program.
     */
    public void unbind() {
        glUseProgram(0);
    }

    /**
     * Disposes of the shader program and frees resources.
     */
    public void cleanup() {
        unbind();
        if (programId != 0) {
            glDeleteProgram(programId);
        }
    }

    /**
     * Gets the location of a uniform variable.
     *
     * @param uniformName the name of the uniform
     * @return the uniform location
     */
    public int getUniformLocation(String uniformName) {
        Integer location = uniformLocations.get(uniformName);

        if (location == null) {
            location = glGetUniformLocation(programId, uniformName);
            uniformLocations.put(uniformName, location);
        }

        return location;
    }

    /**
     * Sets a uniform integer value.
     *
     * @param uniformName the uniform name
     * @param value the integer value
     */
    public void setUniform(String uniformName, int value) {
        glUniform1i(getUniformLocation(uniformName), value);
    }
    
    /**
     * Sets a uniform boolean value.
     *
     * @param uniformName the uniform name
     * @param value the boolean value
     */
    public void setUniform(String uniformName, boolean value) {
        glUniform1i(getUniformLocation(uniformName), value ? 1 : 0);
    }

    /**
     * Sets a uniform float value.
     *
     * @param uniformName the uniform name
     * @param value the float value
     */
    public void setUniform(String uniformName, float value) {
        glUniform1f(getUniformLocation(uniformName), value);
    }

    /**
     * Sets a uniform Vector2f value.
     *
     * @param uniformName the uniform name
     * @param value the Vector2f value
     */
    public void setUniform(String uniformName, Vector2f value) {
        glUniform2f(getUniformLocation(uniformName), value.x, value.y);
    }

    /**
     * Sets a uniform Vector3f value.
     *
     * @param uniformName the uniform name
     * @param value the Vector3f value
     */
    public void setUniform(String uniformName, Vector3f value) {
        glUniform3f(getUniformLocation(uniformName), value.x, value.y, value.z);
    }

    /**
     * Sets a uniform Vector4f value.
     *
     * @param uniformName the uniform name
     * @param value the Vector4f value
     */
    public void setUniform(String uniformName, Vector4f value) {
        glUniform4f(getUniformLocation(uniformName), value.x, value.y, value.z, value.w);
    }

    /**
     * Sets a uniform Matrix4f value.
     *
     * @param uniformName the uniform name
     * @param value the Matrix4f value
     */
    public void setUniform(String uniformName, Matrix4f value) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer fb = stack.mallocFloat(16);
            value.get(fb);
            glUniformMatrix4fv(getUniformLocation(uniformName), false, fb);
        }
    }

    /**
     * Creates a shader program with default shaders for simple 2D rendering.
     *
     * @return a new shader program for 2D rendering
     * @throws Exception if shader creation fails
     */
    public static ShaderProgram createDefaultShader() throws Exception {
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

        // Fragment shader with color and optional texture
        String fragmentShaderSource =
                "#version 120\n" +
                        "varying vec2 fragTexCoord;\n" +
                        "varying vec4 fragColor;\n" +
                        "\n" +
                        "uniform sampler2D textureSampler;\n" +
                        "uniform bool useTexture;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    if (useTexture) {\n" +
                        "        gl_FragColor = texture2D(textureSampler, fragTexCoord) * fragColor;\n" +
                        "    } else {\n" +
                        "        gl_FragColor = fragColor;\n" +
                        "    }\n" +
                        "}\n";

        return new ShaderProgram(vertexShaderSource, fragmentShaderSource);
    }

    /**
     * Creates a shader program for text rendering.
     *
     * @return a new shader program for text rendering
     * @throws Exception if shader creation fails
     */
    public static ShaderProgram createTextShader() throws Exception {
        // Use OpenGL 2.1 compatible shaders for macOS compatibility
        String vertexShaderSource =
                "#version 120\n" +
                        "attribute vec3 position;\n" +
                        "attribute vec2 texCoord;\n" +
                        "\n" +
                        "varying vec2 fragTexCoord;\n" +
                        "\n" +
                        "uniform mat4 transformMatrix;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    gl_Position = transformMatrix * vec4(position, 1.0);\n" +
                        "    fragTexCoord = texCoord;\n" +
                        "}\n";

        // Fragment shader with SDF (Signed Distance Field) text rendering
        String fragmentShaderSource =
                "#version 120\n" +
                        "varying vec2 fragTexCoord;\n" +
                        "\n" +
                        "uniform sampler2D textureSampler;\n" +
                        "uniform vec4 textColor;\n" +
                        "uniform float smoothing;\n" +
                        "\n" +
                        "void main() {\n" +
                        "    float distance = texture2D(textureSampler, fragTexCoord).r;\n" +
                        "    float alpha = smoothstep(0.5 - smoothing, 0.5 + smoothing, distance);\n" +
                        "    gl_FragColor = vec4(textColor.rgb, textColor.a * alpha);\n" +
                        "}\n";

        return new ShaderProgram(vertexShaderSource, fragmentShaderSource);
    }
}