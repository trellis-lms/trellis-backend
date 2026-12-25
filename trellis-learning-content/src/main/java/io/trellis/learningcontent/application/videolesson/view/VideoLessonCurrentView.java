package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/** The assignment that matters now: the active one due first, else the one that ended last. */
public record VideoLessonCurrentView(
    @NotNull String id,
    @NotNull List<AssignmentClassView> classes,
    @NotNull Instant opensAt,
    @NotNull Instant dueAt) {}
