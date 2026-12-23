package io.trellis.assessment.application.questionset.view;

import io.trellis.assessment.application.question.view.QuestionView;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * @param question the revision this exam revision pins
 * @param currentRevision the question's latest revision; larger when it was edited since
 */
public record QuestionSetItemView(
    @NotNull BigDecimal points, @NotNull QuestionView question, int currentRevision) {}
