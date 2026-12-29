package io.trellis.identity.web.rest.dto.feedback;

import io.trellis.identity.domain.feedback.FeedbackState;
import jakarta.validation.constraints.NotNull;

public record ChangeFeedbackStateRequest(@NotNull FeedbackState state) {}
