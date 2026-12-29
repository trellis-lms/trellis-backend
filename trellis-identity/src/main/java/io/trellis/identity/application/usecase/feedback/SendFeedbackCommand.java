package io.trellis.identity.application.usecase.feedback;

import io.trellis.identity.domain.feedback.FeedbackKind;

/** What a person sends; {@code pagePath} already has no query or fragment. */
public record SendFeedbackCommand(
    FeedbackKind kind, String message, String pagePath, String uiLanguage) {}
