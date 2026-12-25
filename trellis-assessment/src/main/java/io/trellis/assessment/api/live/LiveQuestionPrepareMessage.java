package io.trellis.assessment.api.live;

import io.trellis.assessment.api.dto.QuestionType;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * {@code question.prepare}: the prompt, without options. {@code pictures} holds the prompt's and,
 * in random order, the options' pictures.
 */
public record LiveQuestionPrepareMessage(
    @NotNull int position,
    @NotNull int questionCount,
    @NotNull QuestionType type,
    @NotNull String prompt,
    @NotNull Instant opensAt,
    @NotNull List<LivePicture> pictures) {}
