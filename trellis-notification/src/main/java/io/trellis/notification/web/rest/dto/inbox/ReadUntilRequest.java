package io.trellis.notification.web.rest.dto.inbox;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * @param at when the caller loaded the list; items that arrived after it stay unread
 */
public record ReadUntilRequest(@NotNull Instant at) {}
