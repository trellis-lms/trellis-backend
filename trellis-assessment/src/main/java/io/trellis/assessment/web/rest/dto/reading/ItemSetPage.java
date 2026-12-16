package io.trellis.assessment.web.rest.dto.reading;

import io.trellis.assessment.application.view.ItemSetSummaryView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * One keyset page of item sets. Pass {@code nextCursor} as {@code after} to get the next page; it
 * is null exactly when {@code hasNext} is false.
 */
public record ItemSetPage(
    @NotNull List<ItemSetSummaryView> items, String nextCursor, @NotNull boolean hasNext) {}
