package com.example.societysim;

import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.*;
import com.example.societysim.entity.Villager;
import com.example.societysim.tasks.Task;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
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

    // Farm task modes
    public enum FarmTaskMode {
        AUTO,       // Automatically choose plant or harvest
        PLANT_ONLY, // Only plant seeds
        HARVEST_ONLY // Only harvest produce
    }
    private static FarmTaskMode currentFarmTaskMode = FarmTaskMode.AUTO;

    /**
     * Gets the current farm task mode.
     * @return the current FarmTaskMode
     */
    public static FarmTaskMode getFarmTaskMode() {
        return currentFarmTaskMode;
    }

    /**
     * Sets the current farm task mode.
     * @param mode the FarmTaskMode to set
     */
    public static void setFarmTaskMode(FarmTaskMode mode) {
        currentFarmTaskMode = mode;
    }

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
        Scene scene = new Scene(new StackPane(canvas));

        // Handle mouse movement for tooltips
        canvas.addEventHandler(MouseEvent.MOUSE_MOVED, e -> {
            mouseX = e.getX();
            mouseY = e.getY();
        });

        // Handle keyboard input for farm mode cycling
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.M && selectedBuilding instanceof Farm) {
                cycleFarmTaskMode();
            }
        });

        // Handle mouse clicks for selection and farm assignment
        canvas.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            double wx = camera.screenToWorldX(e.getX());
            double wy = camera.screenToWorldY(e.getY());

            // Right click to cycle farm task mode
            if (e.isSecondaryButtonDown() && selectedBuilding instanceof Farm) {
                cycleFarmTaskMode();
                return;
            }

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

                        // If the building is a farm, assign farmers to work there
                        if (b instanceof Farm f) {
                            assignFarmersToFarm(f);
                        } else {
                            // For other buildings (like houses), retain existing behavior
                            for (Villager v : villagers) {
                                if ("Farmer".equals(v.getRole())) {
                                    v.moveTo(
                                            b.getX() + b.getWidth() / 2,
                                            b.getY() + b.getHeight() / 2
                                    );
                                }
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

            // Click on empty space - deselect everything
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
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Cycles through the farm task modes (AUTO -> PLANT_ONLY -> HARVEST_ONLY)
     */
    private void cycleFarmTaskMode() {
        switch (currentFarmTaskMode) {
            case AUTO:
                currentFarmTaskMode = FarmTaskMode.PLANT_ONLY;
                break;
            case PLANT_ONLY:
                currentFarmTaskMode = FarmTaskMode.HARVEST_ONLY;
                break;
            case HARVEST_ONLY:
                currentFarmTaskMode = FarmTaskMode.AUTO;
                break;
        }
    }

    /**
     * Assigns farmers to work at the given farm based on the current farm task mode.
     * This only moves villagers to the farm - the actual tasks will be assigned
     * when they arrive at the location.
     */
    private void assignFarmersToFarm(Farm farm) {
        for (Villager v : villagers) {
            if (!"Farmer".equals(v.getRole())) {
                continue;
            }

            // Move villager to farm - inside the farm area, not just at the edge
            double farmCenterX = farm.getX() + farm.getWidth() / 2;
            double farmCenterY = farm.getY() + farm.getHeight() / 2;

            // Add a small random offset to prevent all villagers going to exact same spot
            double offsetX = (Math.random() - 0.5) * farm.getWidth() * 0.6;
            double offsetY = (Math.random() - 0.5) * farm.getHeight() * 0.6;

            v.moveTo(
                    farmCenterX + offsetX,
                    farmCenterY + offsetY
            );

            // Only interrupt existing task if it's not already a farm task at this farm
            if (v.getTask() != null && v.getTask().hasRequiredLocation()) {
                // Don't interrupt if already working on this farm
                if (v.isAtBuilding(farm)) {
                    continue;
                }
            }

            v.interruptTask();
        }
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
        for (Building b : getAllBuildings()) drawBuildingTooltipIfHover(gc, b);
        for (Villager v : villagers) drawVillagerTooltipIfHover(gc, v);

        // info panels
        drawInfoPanels(gc);

        // FPS/TPS & date
        gc.setFill(Color.WHITE);
        gc.fillText(String.format("FPS: %.1f", currentFps), 10, 20);
        gc.fillText(String.format("TPS: %.1f", currentTps), 10, 40);
        gc.fillText(calendar.getDateString() + " " + calendar.getTimeString(), 10, 60);
        gc.fillText("Season: " + calendar.getSeason(), 10, 80);

        // Farm task mode (if a farm is selected)
        if (selectedBuilding instanceof Farm) {
            String modeText = "Farm Mode: ";
            switch (currentFarmTaskMode) {
                case AUTO:
                    modeText += "AUTO";
                    break;
                case PLANT_ONLY:
                    modeText += "PLANT ONLY";
                    break;
                case HARVEST_ONLY:
                    modeText += "HARVEST ONLY";
                    break;
            }
            gc.fillText(modeText + " (Right-click or press M to cycle)", 10, 100);
        }
    }

    /**
     * Gets all buildings from all villages.
     */
    private List<Building> getAllBuildings() {
        List<Building> allBuildings = new ArrayList<>();
        for (Village village : villages) {
            allBuildings.addAll(village.getBuildings());
        }
        return allBuildings;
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

    private void drawBuildingTooltipIfHover(GraphicsContext gc, Building b) {
        double sx = b.getX() * camera.getScale() + camera.getOffsetX();
        double sy = b.getY() * camera.getScale() + camera.getOffsetY();
        double sw = b.getWidth() * camera.getScale();
        double sh = b.getHeight() * camera.getScale();

        if (mouseX >= sx && mouseX <= sx + sw && mouseY >= sy && mouseY <= sy + sh) {
            StringBuilder info = new StringBuilder(b.getName());

            if (b instanceof Farm) {
                Farm farm = (Farm) b;
                IPlantable crop = farm.getCropType();

                info.append("\nCrop: ").append(crop.getProduceItem().getDisplayName());

                if (farm.hasProduceReady()) {
                    info.append("\nStatus: Ready to harvest");
                    info.append("\nProduce: ").append(farm.getProduceStock());
                } else if (farm.isGrowing()) {
                    info.append("\nStatus: Growing");
                    info.append(String.format("\nProgress: %.1f%%", farm.getGrowthFraction() * 100));
                } else {
                    info.append("\nStatus: Ready for planting");
                }
            }

            drawTooltip(gc, info.toString(), mouseX, mouseY);
        }
    }

    private void drawVillagerTooltipIfHover(GraphicsContext gc, Villager v) {
        double sx = v.getX() * camera.getScale() + camera.getOffsetX();
        double sy = v.getY() * camera.getScale() + camera.getOffsetY();
        double ss = v.getSize() * camera.getScale();

        if (mouseX >= sx && mouseX <= sx + ss && mouseY >= sy && mouseY <= sy + ss) {
            StringBuilder info = new StringBuilder("Villager");
            info.append("\nRole: ").append(v.getRole());

            Task task = v.getTask();
            if (task != null) {
                info.append("\nTask: ").append(task.getName());
                info.append(String.format("\nProgress: %.1f%%", task.getProgressFraction() * 100));
            } else {
                info.append("\nIdle");
            }

            drawTooltip(gc, info.toString(), mouseX, mouseY);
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
        int px = 10, py = 120; // Starting position adjusted for farm mode text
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
        int panelW = 220, panelH = 180; // Increased height for more info
        gc.setFill(Color.web("#222222CC")); gc.fillRect(px, py, panelW, panelH);
        gc.setFill(Color.WHITE);
        gc.fillText("Building: " + selectedBuilding.getName(), px + 10, py + 20);
        if (selectedBuilding instanceof Farm) {
            Farm farm = (Farm) selectedBuilding;
            IPlantable crop = farm.getCropType();
            gc.fillText("Crop: " + crop.getProduceItem().getDisplayName(), px + 10, py + 40);

            // Show farm status with appropriate colors
            if (farm.hasProduceReady()) {
                gc.setFill(Color.GOLD);
                gc.fillText("Status: Ready to harvest!", px + 10, py + 60);
                gc.setFill(Color.WHITE);
                gc.fillText("Produce: " + farm.getProduceStock(), px + 10, py + 80);
                int batches = farm.getAvailableBatches();
                gc.fillText("Batches: " + batches, px + 10, py + 100);
            } else if (farm.isGrowing()) {
                gc.setFill(Color.LIMEGREEN);
                gc.fillText("Status: Growing", px + 10, py + 60);
                gc.setFill(Color.WHITE);
                int planted = farm.getPlantedBatches();
                int prog = farm.getGrowProgress();
                int dur = crop.getGrowDuration();
                gc.fillText("Planted: " + planted + " batch" + (planted == 1 ? "" : "es"), px + 10, py + 80);
                gc.fillText(String.format("Progress: %d / %d (%.1f%%)",
                        prog, dur, farm.getGrowthFraction() * 100), px + 10, py + 100);
            } else if (farm.canPlant()) {
                gc.setFill(Color.LIGHTSKYBLUE);
                gc.fillText("Status: Ready for planting", px + 10, py + 60);
                gc.setFill(Color.WHITE);
                gc.fillText("Seeds needed: " + crop.getSeedsPerBatch() + " per batch", px + 10, py + 80);
            }

            // Show yield information
            gc.fillText("Yield: " + crop.getProducePerBatch() + " produce + " +
                    crop.getSeedReturnPerBatch() + " seeds", px + 10, py + 120);

            // Controls info
            gc.setFill(Color.LIGHTGRAY);
            gc.fillText("Left-click: Send farmers here", px + 10, py + 140);
            gc.fillText("Right-click/M: Change farm mode", px + 10, py + 160);

        } else {
            gc.fillText("Cooking site", px + 10, py + 40);
            gc.fillText("Click → Farmers BAKE here", px + 10, py + 60);
        }
    }

    private void drawVillagerPanel(GraphicsContext gc, int px, int py) {
        gc.setFill(Color.web("#222222CC")); gc.fillRect(px, py, 260, 280);
        gc.setFill(Color.WHITE);
        int y = py + 20;
        gc.fillText("Villager Details:", px + 10, y); y += 20;
        gc.fillText("Role: " + selectedVillager.getRole(), px + 10, y); y += 20;
        gc.fillText(String.format("Age: %.1f yrs", selectedVillager.getAgeYears()), px + 10, y);
        y += 20;

        // Show current task if any
        Task task = selectedVillager.getTask();
        if (task != null) {
            gc.setFill(Color.LIGHTGREEN);
            gc.fillText("Task: " + task.getName(), px + 10, y);
            y += 20;
            gc.fillText(String.format("Progress: %.1f%%",
                            task.getProgressFraction() * 100),
                    px + 10, y);
            y += 20;

            // For location tasks, show if at required location
            if (task.hasRequiredLocation()) {
                if (task.isAtRequiredLocation(selectedVillager)) {
                    gc.setFill(Color.LIGHTGREEN);
                    gc.fillText("At required location", px + 10, y);
                } else {
                    gc.setFill(Color.ORANGE);
                    gc.fillText("Moving to required location", px + 10, y);
                }
                y += 20;
            }
        }

        gc.setFill(Color.WHITE);
        y += 20;
        gc.fillText(String.format("Health: %.1f", selectedVillager.getHealth()), px + 10, y); y += 20;
        gc.fillText(String.format("Hunger: %.1f", selectedVillager.getHunger()), px + 10, y); y += 20;
        gc.fillText(String.format("Stamina: %.1f", selectedVillager.getStamina()), px + 10, y); y += 20;
        gc.fillText(String.format("Happiness: %.1f", selectedVillager.getHappiness()), px + 10, y); y += 20;

        gc.fillText("Inventory:", px + 10, y); y += 20;
        for (ItemStack stack : selectedVillager.getInventory().getStacks()) {
            gc.fillText(stack.toString(), px + 10, y); y += 20;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}