package io.trellis.classroom.application.teachingclass.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * One class of the signed-in student.
 *
 * @param classmates the names of the active members, the student included; names only
 */
public record MyClassView(
    @NotNull String id,
    @NotNull String name,
    String description,
    @NotNull String teacherName,
    boolean archived,
    @NotNull Instant joinedAt,
    @NotNull List<String> classmates) {}
