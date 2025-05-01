package com.example.societysim.rendering;

import org.lwjgl.BufferUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;
import static org.lwjgl.stb.STBImage.*;

/**
 * Central system for loading and managing game resources.
 */
public class ResourceLoader {
    // Resource caches
    private static final Map<String, Integer> textureCache = new HashMap<>();
    private static final Map<String, ShaderProgram> shaderCache = new HashMap<>();
    
    /**
     * Loads a texture from file and caches it.
     * 
     * @param filePath the path to the texture file
     * @return the OpenGL texture ID
     * @throws IOException if the texture cannot be loaded
     */
    public static int loadTexture(String filePath) throws IOException {
        // Check if texture is already loaded
        if (textureCache.containsKey(filePath)) {
            return textureCache.get(filePath);
        }
        
        // Set up STB image parameters
        stbi_set_flip_vertically_on_load(true);
        
        // Load image data
        Path path = Paths.get(filePath);
        ByteBuffer imageData = loadFile(path);
        
        // Create image buffers
        int[] width = new int[1];
        int[] height = new int[1];
        int[] channels = new int[1];
        
        // Decode image
        ByteBuffer data = stbi_load_from_memory(imageData, width, height, channels, STBI_rgb_alpha);
        if (data == null) {
            throw new IOException("Failed to load texture: " + filePath + " - " + stbi_failure_reason());
        }
        
        // Create OpenGL texture
        int textureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, textureId);
        
        // Set texture parameters
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        
        // Upload texture data
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width[0], height[0], 0, GL_RGBA, GL_UNSIGNED_BYTE, data);
        
        // Generate mipmaps
        glGenerateMipmap(GL_TEXTURE_2D);
        
        // Free resources and unbind texture
        stbi_image_free(data);
        glBindTexture(GL_TEXTURE_2D, 0);
        
        // Cache the texture
        textureCache.put(filePath, textureId);
        
        return textureId;
    }
    
    /**
     * Loads a shader program from files and caches it.
     * 
     * @param name the name to identify the shader
     * @param vertexPath the path to the vertex shader
     * @param fragmentPath the path to the fragment shader
     * @return the shader program
     * @throws Exception if the shader cannot be loaded
     */
    public static ShaderProgram loadShader(String name, String vertexPath, String fragmentPath) throws Exception {
        // Check if shader is already loaded
        if (shaderCache.containsKey(name)) {
            return shaderCache.get(name);
        }
        
        // Load shader source code
        String vertexSource = readFile(vertexPath);
        String fragmentSource = readFile(fragmentPath);
        
        // Create shader program
        ShaderProgram shader = new ShaderProgram(vertexSource, fragmentSource);
        
        // Cache the shader
        shaderCache.put(name, shader);
        
        return shader;
    }
    
    /**
     * Reads a text file into a string.
     * 
     * @param filePath the path to the file
     * @return the contents of the file as a string
     * @throws IOException if the file cannot be read
     */
    public static String readFile(String filePath) throws IOException {
        // Try to load from resources first
        try (InputStream in = ResourceLoader.class.getClassLoader().getResourceAsStream(filePath)) {
            if (in != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(in))) {
                    return reader.lines().collect(Collectors.joining("\n"));
                }
            }
        }
        
        // If not found in resources, try the file system
        Path path = Paths.get(filePath);
        return Files.readString(path);
    }
    
    /**
     * Loads a binary file into a ByteBuffer.
     * 
     * @param path the path to the file
     * @return the contents of the file as a ByteBuffer
     * @throws IOException if the file cannot be read
     */
    public static ByteBuffer loadFile(Path path) throws IOException {
        ByteBuffer buffer;
        
        try (ReadableByteChannel rbc = Channels.newChannel(Files.newInputStream(path))) {
            buffer = BufferUtils.createByteBuffer((int) Files.size(path));
            
            while (true) {
                int bytes = rbc.read(buffer);
                if (bytes == -1) {
                    break;
                }
                if (buffer.remaining() == 0) {
                    ByteBuffer newBuffer = BufferUtils.createByteBuffer(buffer.capacity() * 2);
                    buffer.flip();
                    newBuffer.put(buffer);
                    buffer = newBuffer;
                }
            }
        }
        
        buffer.flip();
        return buffer;
    }
    
    /**
     * Cleans up all loaded resources.
     */
    public static void cleanup() {
        // Dispose of all textures
        for (int textureId : textureCache.values()) {
            glDeleteTextures(textureId);
        }
        textureCache.clear();
        
        // Dispose of all shaders
        for (ShaderProgram shader : shaderCache.values()) {
            shader.cleanup();
        }
        shaderCache.clear();
    }
}