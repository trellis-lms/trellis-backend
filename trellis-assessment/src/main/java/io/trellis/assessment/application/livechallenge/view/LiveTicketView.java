package io.trellis.assessment.application.livechallenge.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * @param ticket sent as the second WebSocket subprotocol, after {@code trellis.live.v1}
 * @param url where to connect; it never carries the ticket
 */
public record LiveTicketView(
    @NotNull String ticket, @NotNull String url, @NotNull Instant expiresAt) {}
