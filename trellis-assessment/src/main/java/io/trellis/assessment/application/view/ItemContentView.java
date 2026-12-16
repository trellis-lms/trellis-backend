package io.trellis.assessment.application.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * What a learner sees of an item besides its prompt. One flat shape for every type: a member that
 * does not belong to the item's type is null, or empty for a list. It holds no correct answer.
 */
public record ItemContentView(
    List<ChoiceOptionView> options,
    String clozeText,
    List<PairEntryView> leftEntries,
    List<PairEntryView> rightEntries) {

  public record ChoiceOptionView(@NotNull String id, @NotNull String text) {}

  public record PairEntryView(@NotNull String id, @NotNull String text) {}
}
