package com.example.societysim;

import com.example.societysim.buildings.Building;
import com.example.societysim.buildings.Farm;
import com.example.societysim.buildings.Village;
import com.example.societysim.engine.*;
import com.example.societysim.entity.Villager;
import com.example.societysim.job.BakerJob;
import com.example.societysim.job.FarmerJob;
import com.example.societysim.job.Job;
import com.example.societysim.job.JobManager;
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
import javafx.stage.Stage;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
                if (v.isMouseOver(e.getX(), e.getY(), camera)) {
                    selectedVillager = v;
                    return;
                }
            }

            // Select building
            for (Village vil : villages) {
                for (Building b : vil.getBuildings()) {
                    if (b.isMouseOver(e.getX(), e.getY(), camera)) {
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

        // Check for tooltips and render them
        checkAndRenderTooltips(gc);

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
     * Checks all tooltip providers to see if the mouse is over them,
     * and renders the appropriate tooltip if found.
     */
    private void checkAndRenderTooltips(GraphicsContext gc) {
        // Check villages first (lowest priority)
        for (Village village : villages) {

        }

        // Check buildings
        for (Village village : villages) {
            for (Building building : village.getBuildings()) {
                if (building.isMouseOver(mouseX, mouseY, camera)) {
                    building.createTooltip(mouseX, mouseY).render(gc);
                    return;
                }
            }
        }

        // Check villagers (highest priority)
        for (Villager villager : villagers) {
            if (villager.isMouseOver(mouseX, mouseY, camera)) {
                villager.createTooltip(mouseX, mouseY).render(gc);
                return;
            }
        }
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

    // Add a method to change a villager's job through UI
    private void changeVillagerJob(Villager villager, Class<? extends Job> jobClass) {
        if (villager == null) return;

        // Find the village this villager belongs to
        Village village = null;
        for (Village v : villages) {
            if (villager.getX() >= v.getX() && villager.getX() <= v.getX() + v.getSize() &&
                    villager.getY() >= v.getY() && villager.getY() <= v.getY() + v.getSize()) {
                village = v;
                break;
            }
        }

        if (village != null) {
            JobManager jobManager = village.getJobManager();
            jobManager.assignJob(villager, jobClass);
        }
    }

    private void drawInfoPanels(GraphicsContext gc) {
        int px = 10, py = 120; // Starting position adjusted for farm mode text
        if (selectedBuilding != null) drawBuildingPanel(gc, px, py);
        else if (selectedVillager != null) drawVillagerPanel(gc, px, py);
        else if (selectedVillage != null) drawVillagePanel(gc, px, py);
    }

    private void addJobChangeButtons(GraphicsContext gc, int px, int py) {
        int buttonWidth = 80;
        int buttonHeight = 25;
        int buttonY = py + 310; // Below the existing panel

        // Draw background for buttons
        gc.setFill(Color.web("#222222CC"));
        gc.fillRect(px, buttonY - 30, 280, 90);

        gc.setFill(Color.WHITE);
        gc.fillText("Change Job:", px + 10, buttonY - 10);

        // Farmer button
        gc.setFill(Color.FORESTGREEN);
        gc.fillRect(px + 10, buttonY, buttonWidth, buttonHeight);
        gc.setFill(Color.WHITE);
        gc.fillText("Farmer", px + 25, buttonY + 17);

        // Baker button
        gc.setFill(Color.SANDYBROWN);
        gc.fillRect(px + 100, buttonY, buttonWidth, buttonHeight);
        gc.setFill(Color.WHITE);
        gc.fillText("Baker", px + 120, buttonY + 17);

        // Unemployed button
        gc.setFill(Color.GRAY);
        gc.fillRect(px + 190, buttonY, buttonWidth, buttonHeight);
        gc.setFill(Color.WHITE);
        gc.fillText("Unemployed", px + 195, buttonY + 17);

        // In the mouse click handler for the canvas:
        // if (selectedVillager != null) {
        //    // Check if clicking on job buttons
        //    if (mouseY >= buttonY && mouseY <= buttonY + buttonHeight) {
        //        if (mouseX >= px + 10 && mouseX <= px + 10 + buttonWidth) {
        //            changeVillagerJob(selectedVillager, FarmerJob.class);
        //            return;
        //        }
        //        if (mouseX >= px + 100 && mouseX <= px + 100 + buttonWidth) {
        //            changeVillagerJob(selectedVillager, BakerJob.class);
        //            return;
        //        }
        //        if (mouseX >= px + 190 && mouseX <= px + 190 + buttonWidth) {
        //            selectedVillager.setJob(null); // Remove job
        //            return;
        //        }
        //    }
        // }
    }

    private void drawVillagePanel(GraphicsContext gc, int px, int py) {
        gc.setFill(Color.web("#222222CC")); gc.fillRect(px, py, 200, 160);
        gc.setFill(Color.WHITE);
        gc.fillText("Village: " + selectedVillage.getName(), px + 10, py + 20);
        gc.fillText("Population: " + selectedVillage.getPopulation(), px + 10, py + 40);
        gc.fillText("Buildings: " + selectedVillage.getBuildings().size(), px + 10, py + 60);

        // Job statistics from job manager
        JobManager jobManager = selectedVillage.getJobManager();
        int y = py + 80;

        gc.fillText("Jobs:", px + 10, y); y += 20;
        Map<String, Integer> jobCounts = jobManager.getJobCounts();

        for (Map.Entry<String, Integer> entry : jobCounts.entrySet()) {
            String jobTitle = entry.getKey();
            int count = entry.getValue();

            if (count > 0) {
                gc.fillText(jobTitle + ": " + count, px + 20, y); y += 20;
            }
        }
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
        gc.setFill(Color.web("#222222CC")); gc.fillRect(px, py, 280, 300);
        gc.setFill(Color.WHITE);
        int y = py + 20;
        gc.fillText("Villager Details:", px + 10, y); y += 20;

        // Show job information
        Job job = selectedVillager.getCurrentJob();
        if (job != null) {
            gc.fillText("Job: " + job.getTitle(), px + 10, y); y += 20;
            gc.fillText(job.getDescription(), px + 10, y); y += 20;
            gc.fillText("Level: " + job.getLevel(), px + 10, y); y += 20;
            gc.fillText("Experience: " + job.getExperience() + "/100", px + 10, y); y += 20;
            gc.fillText("Tasks Completed: " + job.getTasksCompleted(), px + 10, y); y += 20;

            // Job-specific bonuses
            if (job instanceof FarmerJob) {
                FarmerJob farmerJob = (FarmerJob) job;
                gc.fillText("Planting Speed: +" + (int)(farmerJob.getPlantingSpeedBonus() * 100) + "%", px + 10, y); y += 20;
                gc.fillText("Harvesting Speed: +" + (int)(farmerJob.getHarvestingSpeedBonus() * 100) + "%", px + 10, y); y += 20;
                gc.fillText("Seed Yield: +" + (int)(farmerJob.getSeedYieldBonus() * 100) + "%", px + 10, y); y += 20;
            } else if (job instanceof BakerJob) {
                BakerJob bakerJob = (BakerJob) job;
                gc.fillText("Baking Speed: +" + (int)(bakerJob.getBakingSpeedBonus() * 100) + "%", px + 10, y); y += 20;
                gc.fillText("Wheat Efficiency: +" + (int)(bakerJob.getWheatEfficiencyBonus() * 100) + "%", px + 10, y); y += 20;
                gc.fillText("Bread Quality: +" + (int)(bakerJob.getBreadQualityBonus() * 100) + "%", px + 10, y); y += 20;
            }
        } else {
            gc.fillText("Job: Unemployed", px + 10, y); y += 20;
        }

        // Current task
        Task task = selectedVillager.getTask();
        if (task != null) {
            gc.setFill(Color.LIGHTGREEN);
            gc.fillText("Task: " + task.getName(), px + 10, y); y += 20;
            gc.fillText(String.format("Progress: %.1f%%", task.getProgressFraction() * 100), px + 10, y); y += 20;
        } else {
            gc.setFill(Color.LIGHTYELLOW);
            gc.fillText("No active task", px + 10, y); y += 20;
        }

        // Rest of villager details...
        gc.setFill(Color.WHITE);
        gc.fillText(String.format("Age: %.1f yrs", selectedVillager.getAgeYears()), px + 10, y); y += 20;
        gc.fillText(String.format("Health: %.1f", selectedVillager.getHealth()), px + 10, y); y += 20;
        gc.fillText(String.format("Hunger: %.1f", selectedVillager.getHunger()), px + 10, y); y += 20;
        gc.fillText(String.format("Stamina: %.1f", selectedVillager.getStamina()), px + 10, y); y += 20;
        gc.fillText(String.format("Happiness: %.1f", selectedVillager.getHappiness()), px + 10, y); y += 20;

        // Inventory
        gc.fillText("Inventory:", px + 10, y); y += 20;
        for (ItemStack stack : selectedVillager.getInventory().getStacks()) {
            gc.fillText(stack.toString(), px + 10, y); y += 20;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}