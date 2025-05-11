package com.example.societysim.job;

import com.example.societysim.engine.ITickable;
import com.example.societysim.buildings.Village;
import com.example.societysim.entity.Villager;


import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages village-wide job assignments and statistics.
 */
public class JobManager implements ITickable {
    private final Village village;
    private final Map<String, List<Villager>> jobDistribution = new HashMap<>();
    private final List<Class<? extends Job>> availableJobClasses = new ArrayList<>();

    /**
     * Creates a job manager for a specific village.
     *
     * @param village the village to manage jobs for
     */
    public JobManager(Village village) {
        this.village = village;
    }

    /**
     * Registers a job type that can be assigned to villagers.
     *
     * @param jobClass the class of the job
     */
    public void registerJobType(Class<? extends Job> jobClass) {
        if (!availableJobClasses.contains(jobClass)) {
            availableJobClasses.add(jobClass);
        }
    }

    /**
     * Creates a new job instance of the specified type.
     *
     * @param jobClass the class of the job to create
     * @return a new instance of the job, or null if creation failed
     */
    public Job createJob(Class<? extends Job> jobClass) {
        try {
            // Most job constructors will expect a village parameter
            return jobClass.getDeclaredConstructor(Village.class).newInstance(village);
        } catch (Exception e) {
            System.err.println("Failed to create job: " + e.getMessage());
            return null;
        }
    }

    /**
     * Assigns a job to a villager.
     *
     * @param villager the villager to assign a job to
     * @param jobClass the type of job to assign
     * @return true if the job was successfully assigned
     */
    public boolean assignJob(Villager villager, Class<? extends Job> jobClass) {
        if (!availableJobClasses.contains(jobClass)) {
            return false;
        }

        Job job = createJob(jobClass);
        if (job == null) {
            return false;
        }

        // Track job in distribution
        String oldRole = villager.getRole();
        jobDistribution.computeIfAbsent(oldRole, k -> new ArrayList<>()).remove(villager);

        // Assign job to villager
        villager.setJob(job);

        // Update distribution
        String newRole = villager.getRole();
        jobDistribution.computeIfAbsent(newRole, k -> new ArrayList<>()).add(villager);

        return true;
    }

    /**
     * Automatically balances jobs based on village needs.
     * The logic can be extended to account for village's specific requirements.
     */
    public void balanceJobs() {
        // Simple example: make sure we have at least one farmer per 3 villagers
        List<Villager> villagers = getAllVillagers();
        if (villagers.isEmpty()) return;

        int farmerCount = getVillagerCountByJob("Farmer");
        int neededFarmers = Math.max(1, villagers.size() / 3);

        if (farmerCount < neededFarmers) {
            // Find unemployed villagers to make farmers
            for (Villager villager : villagers) {
                if (villager.getRole().equals("Unemployed")) {
                    if (assignJob(villager, FarmerJob.class)) {
                        farmerCount++;
                        if (farmerCount >= neededFarmers) break;
                    }
                }
            }
        }

        // Can add more balancing logic for other job types
    }

    /**
     * Gets all villagers in the village.
     *
     * @return list of all villagers
     */
    private List<Villager> getAllVillagers() {
        // This would need to be implemented based on how villagers are tracked
        return village.getVillagers();
    }

    /**
     * Gets the number of villagers with a specific job title.
     *
     * @param jobTitle the job title to count
     * @return the number of villagers with that job
     */
    public int getVillagerCountByJob(String jobTitle) {
        return jobDistribution.getOrDefault(jobTitle, new ArrayList<>()).size();
    }

    /**
     * Gets all villagers with a specific job title.
     *
     * @param jobTitle the job title to look for
     * @return list of villagers with that job
     */
    public List<Villager> getVillagersByJob(String jobTitle) {
        return new ArrayList<>(jobDistribution.getOrDefault(jobTitle, new ArrayList<>()));
    }

    /**
     * Updates the job distribution map based on current villager jobs.
     * This should be called periodically to ensure the map is accurate.
     */
    public void updateJobDistribution() {
        jobDistribution.clear();

        for (Villager villager : getAllVillagers()) {
            String role = villager.getRole();
            jobDistribution.computeIfAbsent(role, k -> new ArrayList<>()).add(villager);
        }
    }

    @Override
    public void tick() {
        // Periodically update job distribution
        if (System.currentTimeMillis() % 100 == 0) {
            updateJobDistribution();
        }

        // Periodically balance jobs if needed
        if (System.currentTimeMillis() % 1000 == 0) {
            balanceJobs();
        }
    }

    /**
     * Gets a map of job titles to counts.
     *
     * @return a map where keys are job titles and values are counts
     */
    public Map<String, Integer> getJobCounts() {
        Map<String, Integer> counts = new HashMap<>();

        for (Map.Entry<String, List<Villager>> entry : jobDistribution.entrySet()) {
            counts.put(entry.getKey(), entry.getValue().size());
        }

        return counts;
    }
}