package io.trellis.assessment.application.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The answer key of an item: only what the owner reads while editing. One flat shape for every
 * type; a member that does not belong to the item's type is null, or empty for a list.
 */
public record AnswerKeyView(
    List<String> correctOptionIds,
    Boolean statementIsTrue,
    List<String> acceptedAnswers,
    List<ClozeBlankView> blanks,
    List<PairMatchView> matches) {

  public record ClozeBlankView(@NotNull String id, @NotNull List<String> acceptedAnswers) {}

  public record PairMatchView(@NotNull String leftEntryId, @NotNull String rightEntryId) {}
}
