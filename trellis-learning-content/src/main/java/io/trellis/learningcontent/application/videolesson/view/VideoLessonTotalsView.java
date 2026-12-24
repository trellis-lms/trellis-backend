package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param languages every language the teacher has a lesson in, for the list's filter
 */
public record VideoLessonTotalsView(@NotNull int lessons, @NotNull List<String> languages) {}
