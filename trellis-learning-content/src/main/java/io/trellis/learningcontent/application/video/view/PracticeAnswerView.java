package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Acknowledgement of a recorded answer.
 *
 * @param outcome how the answer went, decided by the server
 * @param sentenceCard the sentence's review card when this answer called for one, else null
 * @param grading how the server graded it
 */
public record PracticeAnswerView(
    @NotNull String id,
    @NotNull Instant answeredAt,
    @NotNull PracticeOutcome outcome,
    PracticeSentenceCardView sentenceCard,
    @NotNull PracticeGradingView grading) {}
