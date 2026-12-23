package io.trellis.classroom.application.teachingclass.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * One class as its teacher sees it. {@code version} is its ETag.
 *
 * @param studentCount active members
 * @param openInviteCount codes still pending and not expired
 */
public record ClassView(
    @NotNull String id,
    @NotNull String name,
    String description,
    @NotNull String teacherName,
    boolean archived,
    Instant archivedAt,
    long version,
    long studentCount,
    long openInviteCount,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt) {}
