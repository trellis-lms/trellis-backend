package io.trellis.identity.application.view;

import io.trellis.identity.domain.feedback.FeedbackKind;
import io.trellis.identity.domain.feedback.FeedbackState;
import java.time.Instant;

/** One piece of feedback as an administrator sees it. */
public record AdminFeedback(
    Long id,
    FeedbackKind kind,
    FeedbackState state,
    String message,
    String pagePath,
    String uiLanguage,
    long version,
    Instant createdAt,
    Instant updatedAt,
    Long senderId,
    String senderName,
    String senderEmail) {}
