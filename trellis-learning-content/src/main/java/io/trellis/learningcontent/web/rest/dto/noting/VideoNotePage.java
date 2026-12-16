package io.trellis.learningcontent.web.rest.dto.noting;

import io.trellis.learningcontent.application.video.view.VideoNoteView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * One keyset page of a video's notes in timeline order; {@code nextCursor} is null exactly when
 * {@code hasNext} is false.
 */
public record VideoNotePage(
    @NotNull List<VideoNoteView> items, String nextCursor, @NotNull boolean hasNext) {}
