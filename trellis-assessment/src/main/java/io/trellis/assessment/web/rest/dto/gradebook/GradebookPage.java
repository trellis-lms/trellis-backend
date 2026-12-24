package io.trellis.assessment.web.rest.dto.gradebook;

import io.trellis.assessment.application.gradebook.view.GradebookRowView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record GradebookPage(
    @NotNull List<GradebookRowView> items, String nextCursor, boolean hasNext) {}
