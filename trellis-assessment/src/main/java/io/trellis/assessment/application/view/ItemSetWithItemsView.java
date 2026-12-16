package io.trellis.assessment.application.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One item set with every item in order, as its owner reads it. */
public record ItemSetWithItemsView(
    @NotNull ItemSetView itemSet, @NotNull List<ItemWithAnswerKeyView> items) {}
