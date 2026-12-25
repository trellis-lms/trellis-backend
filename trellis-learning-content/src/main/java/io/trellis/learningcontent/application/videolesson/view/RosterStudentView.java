package io.trellis.learningcontent.application.videolesson.view;

import io.trellis.learningcontent.domain.videolesson.value.QuizState;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * @param name null when the account is gone
 * @param className null for a former member
 * @param stepsDone assigned steps in which every key sentence is done
 * @param quiz where the student stands with the exam, null without one
 * @param finishedAt null while not finished
 */
public record RosterStudentView(
    @NotNull String studentId,
    String name,
    String className,
    @NotNull boolean formerMember,
    @NotNull RosterStatus status,
    @NotNull int stepsDone,
    QuizState quiz,
    Instant finishedAt) {}
