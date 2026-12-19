package io.trellis.learningcontent.web.rest.dto.library;

import io.trellis.learningcontent.application.video.view.LibraryVideoView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * One keyset page of the library; {@code nextCursor} is null exactly when {@code hasNext} is false.
 */
public record LibraryVideoPage(
    @NotNull List<LibraryVideoView> items, String nextCursor, @NotNull boolean hasNext) {}
