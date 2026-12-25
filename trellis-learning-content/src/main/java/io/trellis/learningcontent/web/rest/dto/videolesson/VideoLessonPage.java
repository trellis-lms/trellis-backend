package io.trellis.learningcontent.web.rest.dto.videolesson;

import io.trellis.learningcontent.application.videolesson.view.VideoLessonCardView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One keyset page of lessons; {@code nextCursor} is null exactly when {@code hasNext} is false. */
public record VideoLessonPage(
    @NotNull List<VideoLessonCardView> items, String nextCursor, @NotNull boolean hasNext) {}
