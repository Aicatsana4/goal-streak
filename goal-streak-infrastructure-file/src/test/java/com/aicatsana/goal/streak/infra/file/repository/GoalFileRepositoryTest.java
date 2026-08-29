package com.aicatsana.goal.streak.infra.file.repository;

import com.aicatsana.goal.streak.domain.model.Goal;
import com.aicatsana.goal.streak.infra.file.exception.GoalAlreadyExistsException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GoalFileRepositoryTest {

    @TempDir
    private Path tempDir;
    private Path file;
    private GoalFileRepository goalFileRepository;
    private ObjectMapper mapper;

    @BeforeEach
    void createFile() throws IOException {
        this.tempDir = Files.createTempDirectory("goal-test-");
        this.file = tempDir.resolve("goals.json");
        this.mapper = new ObjectMapper();
        this.goalFileRepository = new GoalFileRepository(new GoalFileRepositoryProperties(file.toString()));
    }

    @AfterEach
    void checkTempDir() {
        try {
            Files.deleteIfExists(file);
            Files.deleteIfExists(tempDir);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    @Test
    void create_whenValidDataAndEmptyFile_successful() throws IOException {
        // prepare
        Goal actualGoal = new Goal("my goal", 20);

        // test
        goalFileRepository.create(actualGoal);

        // assert
        Set<Goal> content = mapper.readValue(file.toFile(), new TypeReference<>() {
        });

        assertThat(content).satisfiesExactly(
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(actualGoal.goalDurationInDays());
                }
        );
    }

    @Test
    void create_whenValidData_successful() throws IOException {
        // prepare
        Goal actualGoal1 = new Goal("my goal 1", 10);
        Goal actualGoal2 = new Goal("my goal 2", 20);
        mapper.writeValue(file.toFile(), Set.of(actualGoal1));

        // test
        goalFileRepository.create(actualGoal2);

        // assert
        Set<Goal> content = mapper.readValue(file.toFile(), new TypeReference<>() {
        });

        assertThat(content).satisfiesExactlyInAnyOrder(
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal1.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(actualGoal1.goalDurationInDays());
                },
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal2.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(actualGoal2.goalDurationInDays());
                }
        );
    }

    @Test
    void create_whenAlreadyExistingGoalName_noChange() throws IOException {
        // prepare
        Goal actualGoal1 = new Goal("my goal", 10);
        Goal actualGoalwithExistingName = new Goal("my goal", 20);
        mapper.writeValue(file.toFile(), Set.of(actualGoal1));

        // test & assert
        assertThatThrownBy(() -> goalFileRepository.create(actualGoalwithExistingName))
                .isInstanceOf(GoalAlreadyExistsException.class)
                .hasMessageContaining("Goal already exists");
    }

    @Test
    void create_whenNullGoal_throwsIllegalArgumentException() {
        // prepare
        Goal nullGoal = null;

        // test & assert
        assertThatThrownBy(() -> goalFileRepository.create(nullGoal))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid goal.");
    }

    @Test
    void readAll_whenValidData_successful() throws IOException {
        // prepare
        Goal actualGoal1 = new Goal("my goal 1", 20);
        Goal actualGoal2 = new Goal("my goal 2", 30);
        mapper.writeValue(file.toFile(), Set.of(actualGoal1, actualGoal2));

        // test
        Set<Goal> readContent = goalFileRepository.readAll().orElse(Collections.emptySet());

        // assert
        assertThat(readContent).satisfiesExactlyInAnyOrder(
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal1.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(actualGoal1.goalDurationInDays());
                },
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal2.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(actualGoal2.goalDurationInDays());
                }
        );
    }

    @Test
    void readAll_whenFileDoesNotExist_returnsEmpty() throws IOException {
        // prepare
        Files.deleteIfExists(file);

        // test
        Set<Goal> readContent = goalFileRepository.readAll().orElse(Collections.emptySet());

        // assert
        assertThat(readContent).isEmpty();
    }

    @Test
    void read_whenValidData_successful() throws IOException {
        // prepare
        Goal actualGoal1 = new Goal("my goal 1", 20);
        Goal actualGoal2 = new Goal("my goal 2", 30);
        mapper.writeValue(file.toFile(), Set.of(actualGoal1, actualGoal2));

        // test
        Set<Goal> readContent = goalFileRepository.read(actualGoal1.goalName()).orElse(Collections.emptySet());

        // assert
        assertThat(readContent).satisfiesExactly(
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal1.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(actualGoal1.goalDurationInDays());
                }
        );
    }

    @Test
    void read_whenGoalNameDoesNotExist_returnsEmpty() throws IOException {
        // prepare
        String goalName = "non-existent goal";

        // test
        Set<Goal> readContent = goalFileRepository.read(goalName).orElse(Collections.emptySet());

        // assert
        assertThat(readContent).isEmpty();
    }

    @Test
    void read_whenFileDoesNotExist_returnsEmpty() throws IOException {
        // prepare
        Files.deleteIfExists(file);

        // test
        Set<Goal> readContent = goalFileRepository.read("non-existent goal").orElse(Collections.emptySet());

        // assert
        assertThat(readContent).isEmpty();
    }

    @Test
    void read_whenNullGoalName_throwsIllegalArgumentException() {
        // prepare
        String goalName = null;

        // test & assert
        assertThatThrownBy(() -> goalFileRepository.read(goalName))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid goal name.");
    }

    @Test
    void read_whenBlankGoalName_throwsIllegalArgumentException() {
        // prepare
        String goalName = "  ";

        // test & assert
        assertThatThrownBy(() -> goalFileRepository.read(goalName))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid goal name.");
    }

    @Test
    void update_whenValidData_successful() throws IOException {
        // prepare
        Goal actualGoal1 = new Goal("my goal 1", 20);
        Goal actualGoal2 = new Goal("my goal 2", 30);
        Goal updatedGoal = new Goal("my updated goal", 40);
        mapper.writeValue(file.toFile(), Set.of(actualGoal1, actualGoal2));

        // test
        goalFileRepository.update(actualGoal1.goalName(), updatedGoal);

        // assert
        Set<Goal> content = mapper.readValue(file.toFile(), new TypeReference<>() {
        });
        assertThat(content).satisfiesExactlyInAnyOrder(
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(updatedGoal.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(updatedGoal.goalDurationInDays());
                },
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal2.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(actualGoal2.goalDurationInDays());
                }
        );
    }

    @Test
    void update_whenFileIsEmpty_successful() throws IOException {
        // prepare
        String goalName = "my goal";
        Goal updatedGoal = new Goal("my updated goal", 40);

        // test
        goalFileRepository.update(goalName, updatedGoal);

        // assert
        Set<Goal> content = mapper.readValue(file.toFile(), new TypeReference<>() {
        });
        assertThat(content).isEmpty();
    }

    @Test
    void update_whenGoalAlreadyExists_successful() throws IOException {
        // prepare
        String goalName = "my goal";
        Goal updatedGoal = new Goal("my existing goal", 40);
        mapper.writeValue(file.toFile(), Set.of(updatedGoal));

        // test & assert
        assertThatThrownBy(() -> goalFileRepository.update(goalName, updatedGoal))
                .isInstanceOf(GoalAlreadyExistsException.class)
                .hasMessageContaining("Goal already exists.");
    }

    @Test
    void update_whenFileDoesNotExist_throwsUncheckedIOException() throws IOException {
        // prepare
        Files.deleteIfExists(file);
        Goal expectedUpdatedGoal = new Goal("my updated goal", 30);
        String goalName = "my goal";

        // test
        assertThatThrownBy(() -> goalFileRepository.update(goalName, expectedUpdatedGoal))
                .isInstanceOf(UncheckedIOException.class)
                .hasCauseInstanceOf(IOException.class)
                .hasMessageContaining("File not found");
    }

    @Test
    void update_whenNullNewGoal_throwsIllegalArgumentException() {
        // prepare
        Goal updatedGoal = null;
        String goalName = "my goal";

        // test & assert
        assertThatThrownBy(() -> goalFileRepository.update(goalName, updatedGoal))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid goal.");
    }

    @Test
    void update_whenNullGoalName_throwsIllegalArgumentException() {
        // prepare
        Goal expectedUpdatedGoal = new Goal("my updated goal", 30);
        String goalName = null;

        // test & assert
        assertThatThrownBy(() -> goalFileRepository.update(goalName, expectedUpdatedGoal))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid goal name.");
    }

    @Test
    void update_whenBlankGoalName_throwsIllegalArgumentException() {
        // prepare
        Goal expectedUpdatedGoal = new Goal("my updated goal", 30);
        String goalName = " ";

        // test & assert
        assertThatThrownBy(() -> goalFileRepository.update(goalName, expectedUpdatedGoal))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid goal name.");
    }


    @Test
    void updateGoalDurationInDays_whenValidData_successful() throws IOException {
        // prepare
        Goal actualGoal1 = new Goal("my goal 1", 20);
        Goal actualGoal2 = new Goal("my goal 2", 30);
        int newGoalDurationInDays = 50;
        mapper.writeValue(file.toFile(), Set.of(actualGoal1, actualGoal2));

        // test
        goalFileRepository.updateGoalDurationInDays(actualGoal1.goalName(), newGoalDurationInDays);


        // assert
        Set<Goal> content = mapper.readValue(file.toFile(), new TypeReference<>() {
        });
        assertThat(content).satisfiesExactlyInAnyOrder(
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal1.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(newGoalDurationInDays);
                },
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal2.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(actualGoal2.goalDurationInDays());
                }
        );
    }

    @Test
    void updateGoalDurationInDays_whenNegativeDuration_throwsIllegalArgumentException() {
        // prepare
        int goalDurationInDays = -1;
        String goalName = "my goal";

        // test & assert
        assertThatThrownBy(() -> goalFileRepository.updateGoalDurationInDays(goalName, goalDurationInDays))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid goal duration.");
    }

    @Test
    void updateGoalDurationInDays_whenNullGoalName_throwsIllegalArgumentException() {
        // prepare
        int goalDurationInDays = 30;
        String goalName = null;

        // test & assert
        assertThatThrownBy(() -> goalFileRepository.updateGoalDurationInDays(goalName, goalDurationInDays))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid goal name.");
    }

    @Test
    void updateGoalDurationInDays_whenBlankGoalName_throwsIllegalArgumentException() {
        // prepare
        int goalDurationInDays = 30;
        String goalName = " ";

        // test & assert
        assertThatThrownBy(() -> goalFileRepository.updateGoalDurationInDays(goalName, goalDurationInDays))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid goal name.");
    }

    @Test
    void updateGoalDurationInDaysByGoalName_whenFileDoesNotExist_throwsUncheckedIOException() throws IOException {
        // prepare
        Files.deleteIfExists(file);
        int goalDurationInDays = 30;
        String goalName = "my goal";

        // test
        assertThatThrownBy(() -> goalFileRepository.updateGoalDurationInDays(goalName, goalDurationInDays))
                .isInstanceOf(UncheckedIOException.class)
                .hasCauseInstanceOf(IOException.class)
                .hasMessageContaining("File not found");
    }

    @Test
    void updateGoalDurationInDaysByGoalName_whenFileIsEmpty_successful() throws IOException {
        // prepare
        String goalName = "my goal";
        int goalDurationInDays = 40;

        // test
        goalFileRepository.updateGoalDurationInDays(goalName, goalDurationInDays);

        // assert
        Set<Goal> content = mapper.readValue(file.toFile(), new TypeReference<>() {
        });
        assertThat(content).isEmpty();
    }

    @Test
    void deleteByGoalName_validWithSingleGoal_successful() throws IOException {
        // prepare
        Goal actualGoal = new Goal("my goal", 20);
        mapper.writeValue(file.toFile(), Set.of(actualGoal));

        // test
        goalFileRepository.delete(actualGoal.goalName());

        // assert
        Set<Goal> content = mapper.readValue(file.toFile(), new TypeReference<>() {
        });
        assertThat(content).isEmpty();
    }

    @Test
    void deleteByGoalName_valid_successful() throws IOException {
        // prepare
        Goal actualGoal1 = new Goal("my goal 1", 20);
        Goal actualGoal2 = new Goal("my goal 2", 30);
        mapper.writeValue(file.toFile(), Set.of(actualGoal1, actualGoal2));

        // test
        goalFileRepository.delete(actualGoal1.goalName());

        // assert
        Set<Goal> content = mapper.readValue(file.toFile(), new TypeReference<>() {
        });
        assertThat(content).satisfiesExactly(
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal2.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(actualGoal2.goalDurationInDays());
                }
        ).size().isEqualTo(1);
    }

    @Test
    void deleteByGoalName_validFromEmptyFile_successful() throws IOException {
        // prepare
        Goal actualGoal1 = new Goal("my goal 1", 20);

        // test
        goalFileRepository.delete(actualGoal1.goalName());

        // assert
        Set<Goal> content = mapper.readValue(file.toFile(), new TypeReference<>() {
        });
        assertThat(content).isEmpty();
    }

    @Test
    void deleteByGoalName_whenNullGoalName_throwsIllegalArgumentException() {
        // prepare
        String goalName = null;

        // assert
        assertThatThrownBy(() -> goalFileRepository.delete(goalName))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid goal name.");
    }

    @Test
    void deleteByGoalName_whenBlankGoalName_throwsIllegalArgumentException() {
        // prepare
        String goalName = " ";

        // assert
        assertThatThrownBy(() -> goalFileRepository.delete(goalName))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid goal name.");
    }

    @Test
    void deleteByGoalName__NoChange() throws IOException {
        // prepare
        Files.deleteIfExists(file);

        // test & assert
        assertThatNoException().isThrownBy(() -> goalFileRepository.delete("my goal"));
    }

    @Test
    void deleteByGoalName_nonExistentGoal_noChange() throws IOException {
        // prepare
        Goal actualGoal1 = new Goal("my goal 1", 20);
        Goal actualGoal2 = new Goal("my goal 2", 30);
        mapper.writeValue(file.toFile(), Set.of(actualGoal1, actualGoal2));

        // test
        goalFileRepository.delete("non-existent goal");

        // assert
        Set<Goal> content = mapper.readValue(file.toFile(), new TypeReference<>() {
        });
        assertThat(content).satisfiesExactlyInAnyOrder(
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal1.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(actualGoal1.goalDurationInDays());
                },
                goal -> {
                    assertThat(goal.goalName()).isEqualTo(actualGoal2.goalName());
                    assertThat(goal.goalDurationInDays()).isEqualTo(actualGoal2.goalDurationInDays());
                }
        ).size().isEqualTo(2);
    }
}
