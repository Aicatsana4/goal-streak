package com.aicatsana.goal.streak.infra.file.repository;

import com.aicatsana.goal.streak.domain.model.Goal;
import com.aicatsana.goal.streak.domain.repository.GoalRepository;
import com.aicatsana.goal.streak.infra.file.exception.GoalAlreadyExistsException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class GoalFileRepository implements GoalRepository {

    private final File file;
    private final ObjectMapper mapper;

    public GoalFileRepository(GoalFileRepositoryProperties properties) {
        this.file = new File(properties.goalsFilePath());
        this.mapper = new ObjectMapper().configure(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY, true);
        initializeFile();
    }

    @Override
    public void create(Goal goal) {
        if (goal == null) {
            throw new IllegalArgumentException("Invalid goal.");
        }

        Set<Goal> goals = readGoals();
        if (isExistingGoalName(goal.goalName(), goals)) {
            throw new GoalAlreadyExistsException("Goal already exists.");
        }

        goals.add(goal);
        writeValue(goals);
    }

    @Override
    public Optional<Set<Goal>> readAll() {
        if (!file.exists()) {
            return Optional.empty();
        }

        return Optional.of(readGoals());
    }

    @Override
    public Optional<Set<Goal>> read(String goalName) {
        if (goalName == null || goalName.isBlank()) {
            throw new IllegalArgumentException("Invalid goal name.");
        }

        if (!file.exists()) {
            return Optional.empty();
        }

        Set<Goal> goals = readGoals();
        Set<Goal> filteredGoals = new HashSet<>();
        goals.stream().filter(goal -> goal.goalName().equals(goalName)).forEach(filteredGoals::add);
        return Optional.of(filteredGoals);
    }

    @Override
    public void update(String goalName, Goal newGoal) {
        requireExistingFile();
        if (newGoal == null) {
            throw new IllegalArgumentException("Invalid goal.");
        }

        if (goalName == null || goalName.isBlank()) {
            throw new IllegalArgumentException("Invalid goal name.");
        }

        Set<Goal> goals = readGoals();
        if (isExistingGoalName(newGoal.goalName(), goals)) {
            throw new GoalAlreadyExistsException("Goal already exists.");
        }
        boolean removed = goals.removeIf(goal -> goal.goalName().equals(goalName));
        if (!removed) {
            return;
        }


        goals.add(new Goal(newGoal.goalName(), newGoal.goalDurationInDays()));
        writeValue(goals);
    }

    @Override
    public void updateGoalDurationInDays(String goalName, int goalDurationInDays) {
        requireExistingFile();
        if (goalName == null || goalName.isBlank()) {
            throw new IllegalArgumentException("Invalid goal name.");
        }

        if (goalDurationInDays < 0) {
            throw new IllegalArgumentException("Invalid goal duration.");
        }

        Set<Goal> goals = readGoals();
        boolean removed = goals.removeIf(goal -> goal.goalName().equals(goalName));
        if (!removed) {
            return;
        }

        goals.add(new Goal(goalName, goalDurationInDays));
        writeValue(goals);
    }

    @Override
    public void delete(String goalName) {
        if (goalName == null || goalName.isBlank()) {
            throw new IllegalArgumentException("Invalid goal name.");
        }

        if (file.exists()) {
            Set<Goal> goals = readGoals();
            boolean removed = goals.removeIf(goal -> goal.goalName().equals(goalName));
            if (removed) {
                writeValue(goals);
            }
        }
    }

    private void initializeFile() {
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            if (!file.exists() || file.length() == 0) {
                writeValue(new HashSet<>());
            }
        } catch (UncheckedIOException e) {
            throw e;
        }
    }

    private Set<Goal> readGoals() {
        try {
            if (!file.exists() || file.length() == 0) {
                return new HashSet<>();
            }
            return mapper.readValue(file, new TypeReference<>() {
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void writeValue(Set<Goal> goals) {
        try {
            mapper.writeValue(file, goals);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void requireExistingFile() {
        if (!file.exists()) {
            throw new UncheckedIOException(new FileNotFoundException("File not found."));
        }
    }

    private boolean isExistingGoalName(String goalName, Set<Goal> goals) {
        return goals.stream().anyMatch(goal -> goal.goalName().equals(goalName));
    }
}
