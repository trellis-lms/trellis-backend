package io.trellis.app.platform.dto.home;

import jakarta.validation.constraints.NotNull;

/**
 * @param toDo work to do given through this class; null while the assignments are unavailable
 */
public record LearnerClass(
    @NotNull String classId,
    @NotNull String name,
    @NotNull String teacherName,
    boolean archived,
    Long toDo) {}
