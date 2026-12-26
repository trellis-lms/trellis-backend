package io.trellis.assessment.application.mistake.view;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.MistakeSource;
import io.trellis.assessment.api.dto.MistakeState;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * One thing got wrong. {@code question} is set for an exam or own set question, {@code sentence}
 * for a video sentence.
 *
 * @param origins where it was missed, the latest first
 * @param answer what was given at the last miss; null when unknown or not yet open
 * @param setId the own set and question, to practise it through the set
 */
public record MistakeView(
    @NotNull String id,
    @NotNull MistakeSource source,
    @NotNull MistakeKind kind,
    @NotNull MistakeState state,
    @NotNull int misses,
    @NotNull Instant lastMissedAt,
    Instant fixedAt,
    @NotNull List<MistakeOriginView> origins,
    MistakeAnswerView answer,
    MistakeQuestionView question,
    MistakeSentenceView sentence,
    String setId,
    String questionId) {}
