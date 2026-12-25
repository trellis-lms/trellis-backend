package io.trellis.assessment.application.livechallenge.view;

import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.api.live.LiveOption;
import io.trellis.assessment.api.live.LiveOptionCount;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** A question that was played. A voided one has no right answer and counted for nobody. */
public record LiveQuestionResultView(
    @NotNull Integer position,
    @NotNull QuestionType type,
    @NotNull String prompt,
    @NotNull List<LiveOption> options,
    @NotNull List<String> correctChoices,
    String explanation,
    @NotNull Boolean voided,
    @NotNull List<LiveOptionCount> optionCounts,
    @NotNull Integer answeredCount) {}
