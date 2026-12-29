package io.trellis.identity.domain.feedback;

import java.time.Instant;

/** Feedback as a person sends it; it starts {@link FeedbackState#NEW}. */
public record NewFeedback(
    Long userId,
    FeedbackKind kind,
    String message,
    String pagePath,
    String uiLanguage,
    Instant createdAt) {}
