package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * @param revision number of the last save; 0 while never saved
 * @param saved the last save, or null while never saved
 * @param draft unsaved edits, or null when there are none
 */
public record VideoLessonView(
    @NotNull String id,
    @NotNull int revision,
    LessonContentView saved,
    LessonContentView draft,
    Instant draftSavedAt,
    @NotNull boolean embedRefused,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt,
    @NotNull long version) {}
