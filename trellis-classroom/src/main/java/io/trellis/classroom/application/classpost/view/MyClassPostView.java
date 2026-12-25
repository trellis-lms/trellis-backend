package io.trellis.classroom.application.classpost.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** A published post as a student of its class reads it. */
public record MyClassPostView(
    @NotNull String id,
    @NotNull String classId,
    @NotNull String className,
    String authorName,
    @NotNull String title,
    @NotNull String body,
    boolean pinned,
    @NotNull Instant publishedAt,
    Instant editedAt) {}
