package io.trellis.notification.web.rest.dto.inbox;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * One keyset page of the inbox, newest first: pass {@code nextCursor} as {@code after} to get the
 * next page; it is null exactly when {@code hasNext} is false. {@code loadedAt} is server time from
 * before the items were read: send it to {@code read-until}, so that nothing the caller has not
 * seen is marked. A client clock, or one rounded to whole seconds, marks too much or too little.
 */
public record InboxPage(
    @NotNull List<InboxItemResponse> items,
    String nextCursor,
    @NotNull boolean hasNext,
    @NotNull Instant loadedAt) {}
