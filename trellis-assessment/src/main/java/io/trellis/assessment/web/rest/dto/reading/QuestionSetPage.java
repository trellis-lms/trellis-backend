package io.trellis.assessment.web.rest.dto.reading;

import io.trellis.assessment.application.questionset.view.QuestionSetListItemView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record QuestionSetPage(
    @NotNull List<QuestionSetListItemView> items, String nextCursor, boolean hasNext) {}
