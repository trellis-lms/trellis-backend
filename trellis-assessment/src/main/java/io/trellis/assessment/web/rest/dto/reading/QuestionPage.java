package io.trellis.assessment.web.rest.dto.reading;

import io.trellis.assessment.application.question.view.QuestionListItemView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record QuestionPage(
    @NotNull List<QuestionListItemView> items, String nextCursor, boolean hasNext) {}
