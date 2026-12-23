package io.trellis.learningcontent.web.rest.dto.captionsource;

import io.trellis.learningcontent.application.video.view.CaptionChangeSetView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One keyset page of the history; {@code nextCursor} is null exactly when nothing follows. */
public record CaptionChangePage(
    @NotNull List<CaptionChangeSetView> items, String nextCursor, @NotNull boolean hasNext) {}
