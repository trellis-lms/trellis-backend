package io.trellis.identity.application.view;

import java.time.Instant;

/** What the sender gets back. It is stored for resends, so it holds no text and no name. */
public record FeedbackReceipt(Long id, Instant createdAt) {}
