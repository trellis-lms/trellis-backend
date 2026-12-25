package io.trellis.assessment.web.rest.dto.selfstudy;

import io.trellis.assessment.application.selfstudy.view.PracticeSetListItemView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record PracticeSetPage(
    @NotNull List<PracticeSetListItemView> items, String nextCursor, boolean hasNext) {}
