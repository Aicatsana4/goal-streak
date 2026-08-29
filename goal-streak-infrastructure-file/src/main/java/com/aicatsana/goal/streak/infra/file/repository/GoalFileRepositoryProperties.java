package com.aicatsana.goal.streak.infra.file.repository;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "goal-file-repository")
public record GoalFileRepositoryProperties(String goalsFilePath) {
}
