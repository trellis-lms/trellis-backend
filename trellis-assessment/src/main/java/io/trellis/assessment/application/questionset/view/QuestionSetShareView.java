package io.trellis.assessment.application.questionset.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * One person an exam is shared with, as its owner sees them.
 *
 * @param id names the share when revoking it; never shown
 */
public record QuestionSetShareView(
    @NotNull String id, @NotNull String name, String email, @NotNull Instant sharedAt) {}
