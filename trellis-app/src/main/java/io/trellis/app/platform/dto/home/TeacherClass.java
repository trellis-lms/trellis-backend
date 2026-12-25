package io.trellis.app.platform.dto.home;

import jakarta.validation.constraints.NotNull;

/**
 * @param toGrade papers of its students waiting for marking; null while the rounds are unavailable
 */
public record TeacherClass(
    @NotNull String classId, @NotNull String name, int students, Long toGrade) {}
