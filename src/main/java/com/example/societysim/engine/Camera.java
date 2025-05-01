package com.example.societysim.engine;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.transform.Affine;

/**
 * Encapsulates camera panning, zooming, and coordinate transforms.
 */
public class Camera {
    private double offsetX = 0, offsetY = 0;
    private double scale = 1;

    // Drag state
    private double lastDragX = 0, lastDragY = 0;
    private boolean dragging = false;

    /**
     * Attach mouse handlers to the canvas for pan & zoom.
     */
    public void attachHandlers(Canvas canvas) {
        canvas.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            if (e.isPrimaryButtonDown()) {
                dragging = true;
                lastDragX = e.getX();
                lastDragY = e.getY();
            }
        });
        canvas.addEventHandler(MouseEvent.MOUSE_DRAGGED, e -> {
            if (dragging) {
                offsetX += e.getX() - lastDragX;
                offsetY += e.getY() - lastDragY;
                lastDragX = e.getX();
                lastDragY = e.getY();
            }
        });
        canvas.addEventHandler(MouseEvent.MOUSE_RELEASED, e -> {
            dragging = false;
        });
        canvas.addEventHandler(ScrollEvent.SCROLL, e -> {
            double oldScale = scale;
            scale *= Math.pow(1.001, e.getDeltaY());
            double factor = scale / oldScale;
            // zoom relative to cursor
            offsetX -= (e.getX() - offsetX) * (factor - 1);
            offsetY -= (e.getY() - offsetY) * (factor - 1);
        });
    }

    /**
     * Apply camera transform to the GraphicsContext.
     */
    public void begin(GraphicsContext gc) {
        gc.translate(offsetX, offsetY);
        gc.scale(scale, scale);
    }

    /**
     * Reset any transforms on the GraphicsContext.
     */
    public void end(GraphicsContext gc) {
        gc.setTransform(new Affine());
    }

    /**
     * Convert screen (canvas) coordinates to world coordinates.
     */
    public double screenToWorldX(double screenX) {
        return (screenX - offsetX) / scale;
    }
    public double screenToWorldY(double screenY) {
        return (screenY - offsetY) / scale;
    }

    /**
     * Getters for camera state (if needed).
     */
    public double getOffsetX() { return offsetX; }
    public double getOffsetY() { return offsetY; }
    public double getScale()   { return scale;   }
}
