package com.example.societysim;


import com.example.societysim.engine.*;
import com.example.societysim.entity.Villager;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class GameApp extends Application {
    // Simulation & timing
    private SimulationEngine engine;
    private CalendarSystem calendar;
    private static final int TICKS_PER_SECOND = 20;
    private static final long SIM_STEP_NS = 1_000_000_000L / TICKS_PER_SECOND;
    private long lastSimTime = 0, lastFpsTime = 0, lastTpsTime = 0;
    private int frameCount = 0, tickCount = 0;
    private double currentFps = 0, currentTps = 0;

    // World
    private final List<Village> villages = new ArrayList<>();
    private final List<Villager> villagers = new ArrayList<>();

    // Camera & input
    private Camera camera;
    private double mouseX = 0, mouseY = 0;

    // Selection
    private Village selectedVillage = null;
    private Villager selectedVillager = null;
    private Building selectedBuilding = null;

    @Override
    public void start(Stage stage) {
        // Setup simulation
        engine = new SimulationEngine(Duration.ofSeconds(1));
        engine.registerSystem(new PopulationSystem());
        engine.registerSystem(new ProductionSystem());
        engine.registerSystem(new TradeSystem());
        calendar = new CalendarSystem(1000, 1, 1, 6, 0);
        engine.registerSystem(calendar);

        // Create world
        Village village = new Village("Village A", 300, 80, 200, 100);
        villages.add(village);
        engine.registerSystem(village);

        Building house = new Building("House",
                village.getX() + 20, village.getY() + 40, 30, 30);
        village.addBuilding(house);
        engine.registerSystem(house);

        Farm farm = new Farm(
                village.getX() + 60, village.getY() + 40,
                40, 40, new WheatPlantable()
        );
        village.addBuilding(farm);
        engine.registerSystem(farm);

        Villager farmer = new Villager(village, 8);
        farmer.setRole("Farmer");
        farmer.getInventory().add(new ItemStack(
                new WheatPlantable().getSeedItem(), 5));
        villagers.add(farmer);
        engine.registerSystem(farmer);

        // Canvas & camera
        Canvas canvas = new Canvas(800, 600);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        camera = new Camera();
        camera.attachHandlers(canvas);

        // Input handlers
        canvas.addEventHandler(MouseEvent.MOUSE_MOVED, e -> {
            mouseX = e.getX();
            mouseY = e.getY();
        });
        canvas.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            double wx = camera.screenToWorldX(e.getX());
            double wy = camera.screenToWorldY(e.getY());
            selectedVillager = null;
            selectedBuilding = null;
            selectedVillage = null;
            // Select villager
            for (Villager v : villagers) {
                double cx = v.getX() + v.getSize() / 2;
                double cy = v.getY() + v.getSize() / 2;
                if (Math.hypot(wx - cx, wy - cy) <= v.getSize() / 2) {
                    selectedVillager = v;
                    return;
                }
            }
            // Select building
            for (Village vil : villages) {
                for (Building b : vil.getBuildings()) {
                    if (wx >= b.getX() && wx <= b.getX() + b.getWidth()
                            && wy >= b.getY() && wy <= b.getY() + b.getHeight()) {
                        selectedBuilding = b;
                        // send farmers to work/bake here
                        for (Villager v : villagers) {
                            if ("Farmer".equals(v.getRole())) {
                                v.moveTo(
                                        b.getX() + b.getWidth() / 2,
                                        b.getY() + b.getHeight() / 2
                                );
                            }
                        }
                        return;
                    }
                }
            }
            // Select village
            for (Village vil : villages) {
                if (wx >= vil.getX() && wx <= vil.getX() + vil.getSize()
                        && wy >= vil.getY() && wy <= vil.getY() + vil.getSize()) {
                    selectedVillage = vil;
                    return;
                }
            }
        });

        // Main loop
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastSimTime == 0)
                    lastSimTime = lastFpsTime = lastTpsTime = now;
                if (now - lastSimTime >= SIM_STEP_NS) {
                    engine.tick();
                    lastSimTime += SIM_STEP_NS;
                    tickCount++;
                    villagers.removeIf(v -> !v.isAlive());
                }
                updateFps(now);
                updateTps(now);
                render(gc);
            }
        }.start();

        stage.setTitle("Medieval Economy Simulation");
        stage.setScene(new Scene(new StackPane(canvas)));
        stage.show();
    }

    private void updateFps(long now) {
        frameCount++;
        if (now - lastFpsTime >= 1_000_000_000L) {
            currentFps = frameCount * 1_000_000_000.0 / (now - lastFpsTime);
            frameCount = 0;
            lastFpsTime = now;
        }
    }

    private void updateTps(long now) {
        if (now - lastTpsTime >= 1_000_000_000L) {
            currentTps = tickCount * 1_000_000_000.0 / (now - lastTpsTime);
            tickCount = 0;
            lastTpsTime = now;
        }
    }

    private void render(GraphicsContext gc) {
        double w = gc.getCanvas().getWidth();
        double h = gc.getCanvas().getHeight();
        // clear screen
        camera.end(gc);
        gc.setFill(Color.web("#111111"));
        gc.fillRect(0, 0, w, h);

        // world
        camera.begin(gc);
        for (Village vil : villages) vil.render(gc);
        for (Villager v : villagers) v.render(gc);
        if (selectedVillage != null) drawSelection(gc, selectedVillage);
        if (selectedVillager != null) drawSelection(gc, selectedVillager);
        if (selectedBuilding != null) drawSelection(gc, selectedBuilding);
        camera.end(gc);

        // tooltips
        for (Village vil : villages) drawTooltipIfHover(gc, vil);
        // info panels
        drawInfoPanels(gc);

        // FPS/TPS & date
        gc.setFill(Color.WHITE);
        gc.fillText(String.format("FPS: %.1f", currentFps), 10, 20);
        gc.fillText(String.format("TPS: %.1f", currentTps), 10, 40);
        gc.fillText(calendar.getDateString() + " " + calendar.getTimeString(), 10, 60);
        gc.fillText("Season: " + calendar.getSeason(), 10, 80);
    }

    private void drawSelection(GraphicsContext gc, Village vil) {
        gc.setStroke(Color.YELLOW);
        gc.setLineWidth(2.0 / camera.getScale());
        gc.strokeRect(vil.getX(), vil.getY(), vil.getSize(), vil.getSize());
    }

    private void drawSelection(GraphicsContext gc, Villager v) {
        gc.setStroke(Color.GOLD);
        gc.setLineWidth(2.0 / camera.getScale());
        gc.strokeOval(v.getX(), v.getY(), v.getSize(), v.getSize());
    }

    private void drawSelection(GraphicsContext gc, Building b) {
        gc.setStroke(Color.CYAN);
        gc.setLineWidth(2.0 / camera.getScale());
        gc.strokeRect(b.getX(), b.getY(), b.getWidth(), b.getHeight());
    }

    private void drawTooltipIfHover(GraphicsContext gc, Village vil) {
        double sx = vil.getX() * camera.getScale() + camera.getOffsetX();
        double sy = vil.getY() * camera.getScale() + camera.getOffsetY();
        double ss = vil.getSize() * camera.getScale();
        if (mouseX >= sx && mouseX <= sx + ss && mouseY >= sy && mouseY <= sy + ss) {
            long count = villagers.stream().filter(v ->
                            v.isAlive()
                                    && v.getX() >= vil.getX()
                                    && v.getX() <= vil.getX() + vil.getSize()
                                    && v.getY() >= vil.getY()
                                    && v.getY() <= vil.getY() + vil.getSize())
                    .count();
            String info = String.format("%s\nEntities: %d\nSize: %.0f",
                    vil.getName(), count, vil.getSize());
            drawTooltip(gc, info, mouseX, mouseY);
        }
    }

    private void drawTooltip(GraphicsContext gc, String info, double tx, double ty) {
        String[] lines = info.split("\\n");
        Text t = new Text(lines[0]);
        t.setFont(gc.getFont());
        double tw = 0;
        for (String l : lines) {
            tw = Math.max(tw, new Text(l).getLayoutBounds().getWidth());
        }
        double th = lines.length * (t.getLayoutBounds().getHeight() + 2);

        gc.setFill(Color.web("#000000CC"));
        gc.fillRect(tx + 10, ty - th, tw + 10, th + 6);
        gc.setFill(Color.WHITE);
        double y = ty - th + 6;
        for (String l : lines) {
            gc.fillText(l, tx + 15, y);
            y += t.getLayoutBounds().getHeight() + 2;
        }
    }

    private void drawInfoPanels(GraphicsContext gc) {
        int px = 10, py = 100;
        if (selectedBuilding != null) drawBuildingPanel(gc, px, py);
        else if (selectedVillager != null) drawVillagerPanel(gc, px, py);
        else if (selectedVillage != null) drawVillagePanel(gc, px, py);
    }

    private void drawVillagePanel(GraphicsContext gc, int px, int py) {
        gc.setFill(Color.web("#222222CC")); gc.fillRect(px, py, 200, 100);
        gc.setFill(Color.WHITE);
        gc.fillText("Village: " + selectedVillage.getName(), px + 10, py + 20);
        long cnt = villagers.stream().filter(v ->
                        v.isAlive()
                                && v.getX() >= selectedVillage.getX()
                                && v.getX() <= selectedVillage.getX() + selectedVillage.getSize()
                                && v.getY() >= selectedVillage.getY()
                                && v.getY() <= selectedVillage.getY() + selectedVillage.getSize())
                .count();
        gc.fillText("Entities: " + cnt, px + 10, py + 40);
        gc.fillText(String.format("Size: %.0f", selectedVillage.getSize()), px + 10, py + 60);
        gc.fillText("Buildings: " + selectedVillage.getBuildings().size(), px + 10, py + 80);
    }

    private void drawBuildingPanel(GraphicsContext gc, int px, int py) {
        int panelW = 220, panelH = 120;
        gc.setFill(Color.web("#222222CC")); gc.fillRect(px, py, panelW, panelH);
        gc.setFill(Color.WHITE);
        gc.fillText("Building: " + selectedBuilding.getName(), px + 10, py + 20);
        if (selectedBuilding instanceof Farm) {
            Farm farm = (Farm) selectedBuilding;
            IPlantable crop = farm.getCropType();
            gc.fillText("Crop: " + crop.getProduceItem().getDisplayName(), px + 10, py + 40);
            int planted = farm.getPlantedBatches();
            int prog = farm.getGrowProgress();
            int dur = crop.getGrowDuration();
            gc.fillText("Planted: " + planted + " batch" + (planted == 1 ? "" : "es"), px + 10, py + 60);
            gc.fillText(String.format("Progress: %d / %d ticks", prog, dur), px + 10, py + 80);
            gc.fillText("Produce: " + farm.getProduceStock(), px + 10, py + 100);
        } else {
            gc.fillText("Cooking site", px + 10, py + 40);
            gc.fillText("Click → Farmers BAKE here", px + 10, py + 60);
        }
    }

    private void drawVillagerPanel(GraphicsContext gc, int px, int py) {
        gc.setFill(Color.web("#222222CC")); gc.fillRect(px, py, 260, 260);
        gc.setFill(Color.WHITE);
        int y = py + 20;
        gc.fillText("Villager Details:", px + 10, y); y += 20;
        gc.fillText("Role: " + selectedVillager.getRole(), px + 10, y); y += 20;
        gc.fillText(String.format("Age: %.1f yrs", selectedVillager.getAgeYears()), px + 10, y);
        y += 40;
        gc.fillText(String.format("Health: %.1f", selectedVillager.getHealth()), px + 10, y); y += 20;
        gc.fillText(String.format("Hunger: %.1f", selectedVillager.getHunger()), px + 10, y); y += 20;
        gc.fillText("Inventory:", px + 10, y); y += 20;
        for (com.example.societysim.ItemStack stack : selectedVillager.getInventory().getStacks()) {
            gc.fillText(stack.toString(), px + 10, y); y += 20;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
