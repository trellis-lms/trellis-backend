package io.trellis.assessment.api.live;

import io.trellis.assessment.api.dto.QuestionType;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/** {@code question.open}: what may be answered until {@code closesAt}. */
public record LiveQuestionOpenMessage(
    @NotNull int position,
    @NotNull int questionCount,
    @NotNull QuestionType type,
    @NotNull String prompt,
    @NotNull List<LiveOption> options,
    @NotNull Instant opensAt,
    @NotNull Instant closesAt,
    @NotNull List<LivePicture> pictures) {}
