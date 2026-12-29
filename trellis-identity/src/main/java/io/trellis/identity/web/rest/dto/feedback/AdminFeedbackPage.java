package io.trellis.identity.web.rest.dto.feedback;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One keyset page of feedback; pass {@code nextCursor} as {@code after} to get the next one. */
public record AdminFeedbackPage(
    @NotNull List<AdminFeedbackView> items, String nextCursor, @NotNull boolean hasNext) {}
