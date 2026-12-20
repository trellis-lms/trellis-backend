package io.trellis.learningcontent.web.rest.dto.practicing;

import io.trellis.learningcontent.application.video.view.PracticeHistoryEntryView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * One keyset page of the practice history; {@code nextCursor} is null exactly when {@code hasNext}
 * is false.
 */
public record PracticeHistoryPage(
    @NotNull List<PracticeHistoryEntryView> items, String nextCursor, @NotNull boolean hasNext) {}
