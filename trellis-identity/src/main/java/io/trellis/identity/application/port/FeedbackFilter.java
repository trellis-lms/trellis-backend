package io.trellis.identity.application.port;

import io.trellis.identity.domain.feedback.FeedbackKind;
import io.trellis.identity.domain.feedback.FeedbackState;

/** Validated filters of the feedback list; null means not filtered. */
public record FeedbackFilter(String search, FeedbackKind kind, FeedbackState state) {}
