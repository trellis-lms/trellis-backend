package io.trellis.identity.web.rest.dto.feedback;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record FeedbackReceiptView(@NotNull String id, @NotNull Instant createdAt) {}
