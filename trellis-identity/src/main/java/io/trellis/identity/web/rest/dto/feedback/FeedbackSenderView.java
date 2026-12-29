package io.trellis.identity.web.rest.dto.feedback;

import jakarta.validation.constraints.NotNull;

/** Who sent it; name and address are absent once the account no longer has them. */
public record FeedbackSenderView(@NotNull String id, String displayName, String email) {}
