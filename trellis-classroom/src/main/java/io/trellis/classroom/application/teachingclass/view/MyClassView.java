package io.trellis.classroom.application.teachingclass.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * One class of the signed-in student.
 *
 * @param studentCount the active members, the student included; their names are a list of their own
 */
public record MyClassView(
    @NotNull String id,
    @NotNull String name,
    String description,
    @NotNull String teacherName,
    boolean archived,
    @NotNull Instant joinedAt,
    long studentCount) {}
