package io.trellis.learningcontent.application.videolesson.view;

import io.trellis.learningcontent.domain.videolesson.value.LessonStatus;
import jakarta.validation.constraints.NotNull;

/**
 * @param current null while never given to a class
 * @param overdue students past a due date who have not finished, over every assignment
 */
public record VideoLessonCardView(
    @NotNull String id,
    @NotNull String videoId,
    @NotNull String title,
    @NotNull String channelName,
    @NotNull String language,
    @NotNull int durationSeconds,
    @NotNull int keySentenceCount,
    @NotNull int wordCount,
    @NotNull LessonStatus status,
    @NotNull boolean hasDraft,
    @NotNull boolean embedRefused,
    VideoLessonCurrentView current,
    @NotNull int overdue,
    @NotNull VideoLessonFiguresView figures) {}
