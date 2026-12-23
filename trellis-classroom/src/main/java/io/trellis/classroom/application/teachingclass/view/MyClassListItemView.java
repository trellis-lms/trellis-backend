package io.trellis.classroom.application.teachingclass.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** A class the signed-in student is in. */
public record MyClassListItemView(
    @NotNull String id,
    @NotNull String name,
    String description,
    @NotNull String teacherName,
    boolean archived,
    @NotNull Instant joinedAt,
    long studentCount) {}
