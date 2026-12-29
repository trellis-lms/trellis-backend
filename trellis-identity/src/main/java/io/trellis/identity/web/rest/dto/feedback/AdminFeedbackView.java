package io.trellis.identity.web.rest.dto.feedback;

import io.trellis.identity.domain.feedback.FeedbackKind;
import io.trellis.identity.domain.feedback.FeedbackState;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** {@code pagePath} is text to show, not a link; {@code version} goes back in {@code If-Match}. */
public record AdminFeedbackView(
    @NotNull String id,
    @NotNull FeedbackKind kind,
    @NotNull FeedbackState state,
    @NotNull String message,
    String pagePath,
    @NotNull String uiLanguage,
    @NotNull long version,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt,
    @NotNull FeedbackSenderView sender) {}
