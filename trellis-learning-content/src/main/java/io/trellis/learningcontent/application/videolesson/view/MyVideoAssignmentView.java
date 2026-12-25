package io.trellis.learningcontent.application.videolesson.view;

import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * An assigned lesson as its student sees it.
 *
 * @param open whether the opening time has come; nothing can be written before
 * @param content the pinned revision, null until the lesson is open
 */
public record MyVideoAssignmentView(
    @NotNull String id,
    @NotNull String title,
    @NotNull String className,
    @NotNull Instant opensAt,
    @NotNull Instant dueAt,
    @NotNull List<LessonStep> steps,
    @NotNull boolean open,
    @NotNull int keySentenceCount,
    @NotNull List<LessonWordView> words,
    LessonContentView content,
    @NotNull MyLessonProgressView progress) {}
