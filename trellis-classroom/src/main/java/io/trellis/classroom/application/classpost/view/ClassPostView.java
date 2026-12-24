package io.trellis.classroom.application.classpost.view;

import io.trellis.classroom.api.dto.ClassPostState;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** One post as its teacher sees it. {@code version} is its ETag. */
public record ClassPostView(
    @NotNull String id,
    @NotNull String classId,
    @NotNull String title,
    @NotNull String body,
    @NotNull ClassPostState state,
    boolean pinned,
    Instant publishedAt,
    Instant editedAt,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt,
    long version) {}
