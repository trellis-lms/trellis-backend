package io.trellis.app.config;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * The flags a browser is told about, and the only declaration of which ones those are: a flag is
 * client-visible by being a component here, named as in {@link FeatureFlags}.
 */
public record ClientFeatureFlags(
    @Schema(description = "Whether the notification list has a search box.") @NotNull
        boolean notificationSearch,
    @Schema(description = "Whether an exam can be taken through its link without an account.")
        @NotNull
        boolean guestExamLinks,
    @Schema(description = "Whether classes are open.") @NotNull boolean classes,
    @Schema(description = "Whether exams and everything made of exam questions are open.") @NotNull
        boolean exams,
    @Schema(description = "Whether review cards, saved items and streaks are open.") @NotNull
        boolean myLearning,
    @Schema(description = "Whether self-study video and flashcard review are released.") @NotNull
        boolean videoTranscripts) {}
