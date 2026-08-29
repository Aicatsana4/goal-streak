package com.aicatsana.goal.streak.domain.repository;

import com.aicatsana.goal.streak.domain.model.Goal;

import java.util.Optional;
import java.util.Set;

public interface GoalRepository {
    void create(Goal goal);

    Optional<Set<Goal>> readAll();

    Optional<Set<Goal>> read(String goalName);

    void update(String goalName, Goal newGoal);

    void updateGoalDurationInDays(String goalName, int goalDurationInDays);

    void delete(String goalName);
}
