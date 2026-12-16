package io.trellis.assessment.web.rest.dto.authoring;

import io.trellis.assessment.api.dto.ItemType;
import io.trellis.assessment.domain.model.ChoiceOption;
import io.trellis.assessment.domain.model.ClozeBlank;
import io.trellis.assessment.domain.model.MediaAnchor;
import io.trellis.assessment.domain.model.PairEntry;
import io.trellis.assessment.domain.model.PairMatch;
import io.trellis.assessment.domain.model.SubmittedItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Body of add and update item. One flat shape for every type, so the contract needs no
 * polymorphism: Bean Validation pins what each member looks like, and {@code SubmittedItemRules}
 * decides per type which members are required and which are not allowed, reporting every problem at
 * once.
 *
 * @param options choice types: the options, each with an id the author keeps stable
 * @param correctOptionIds choice types: ids of the correct options
 * @param correct true or false type: the correct answer
 * @param acceptedAnswers short answer type: answers accepted after normalization
 * @param clozeText cloze type: text with a {@code {{id}}} marker per blank
 * @param blanks cloze type: the accepted answers of each blank
 * @param leftEntries pair type: the left column
 * @param rightEntries pair type: the right column
 * @param matches pair type: which left entry goes with which right entry
 */
public record ItemRequest(
    @NotNull ItemType type,
    @NotNull String prompt,
    String explanation,
    @Valid MediaAnchorRequest mediaAnchor,
    @Valid List<@NotNull ChoiceOptionRequest> options,
    List<@NotNull String> correctOptionIds,
    Boolean statementIsTrue,
    List<@NotNull String> acceptedAnswers,
    String clozeText,
    @Valid List<@NotNull ClozeBlankRequest> blanks,
    @Valid List<@NotNull PairEntryRequest> leftEntries,
    @Valid List<@NotNull PairEntryRequest> rightEntries,
    @Valid List<@NotNull PairMatchRequest> matches) {

  public SubmittedItem toInput() {
    return new SubmittedItem(
        type,
        prompt,
        explanation,
        mediaAnchor == null ? null : mediaAnchor.toAnchor(),
        options == null ? null : options.stream().map(ChoiceOptionRequest::toOption).toList(),
        correctOptionIds,
        statementIsTrue,
        acceptedAnswers,
        clozeText,
        blanks == null ? null : blanks.stream().map(ClozeBlankRequest::toBlank).toList(),
        leftEntries == null ? null : leftEntries.stream().map(PairEntryRequest::toSide).toList(),
        rightEntries == null ? null : rightEntries.stream().map(PairEntryRequest::toSide).toList(),
        matches == null ? null : matches.stream().map(PairMatchRequest::toMatch).toList());
  }

  public record MediaAnchorRequest(
      @NotNull String videoId, @NotNull Long startMs, @NotNull Long endMs) {
    MediaAnchor toAnchor() {
      return new MediaAnchor(videoId, startMs, endMs);
    }
  }

  public record ChoiceOptionRequest(@NotNull String id, @NotNull String text) {
    ChoiceOption toOption() {
      return new ChoiceOption(id, text);
    }
  }

  public record ClozeBlankRequest(
      @NotNull String id, @NotNull List<@NotNull String> acceptedAnswers) {
    ClozeBlank toBlank() {
      return new ClozeBlank(id, acceptedAnswers);
    }
  }

  public record PairEntryRequest(@NotNull String id, @NotNull String text) {
    PairEntry toSide() {
      return new PairEntry(id, text);
    }
  }

  public record PairMatchRequest(@NotNull String leftEntryId, @NotNull String rightEntryId) {
    PairMatch toMatch() {
      return new PairMatch(leftEntryId, rightEntryId);
    }
  }
}
