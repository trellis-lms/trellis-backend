package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** What an autosave needs back. */
public record LessonDraftView(@NotNull long version, @NotNull Instant draftSavedAt) {}
