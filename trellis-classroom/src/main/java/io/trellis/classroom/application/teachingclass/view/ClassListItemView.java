package io.trellis.classroom.application.teachingclass.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** One row of a teacher's class list, with its counts from one batched query. */
public record ClassListItemView(
    @NotNull String id,
    @NotNull String name,
    String description,
    boolean archived,
    Instant archivedAt,
    long version,
    long studentCount,
    long openInviteCount,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt) {}
