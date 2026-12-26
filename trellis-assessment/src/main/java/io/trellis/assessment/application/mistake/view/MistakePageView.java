package io.trellis.assessment.application.mistake.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * One page of the notebook.
 *
 * @param open the still wrong entries passing the other filters
 * @param fixed the fixed entries passing the other filters
 */
public record MistakePageView(
    @NotNull List<MistakeView> items,
    @NotNull int page,
    @NotNull int size,
    @NotNull long total,
    @NotNull long open,
    @NotNull long fixed) {}
