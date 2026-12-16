package io.trellis.app.assessment;

import io.trellis.assessment.api.dto.ItemType;
import io.trellis.assessment.web.rest.dto.authoring.ItemRequest;
import io.trellis.assessment.web.rest.dto.authoring.ItemRequest.ChoiceOptionRequest;
import io.trellis.assessment.web.rest.dto.authoring.ItemRequest.ClozeBlankRequest;
import io.trellis.assessment.web.rest.dto.authoring.ItemRequest.MediaAnchorRequest;
import io.trellis.assessment.web.rest.dto.authoring.ItemRequest.PairEntryRequest;
import io.trellis.assessment.web.rest.dto.authoring.ItemRequest.PairMatchRequest;
import java.util.List;

/** One valid item of each type, in neutral sample data. */
final class ItemSamples {
  static final String VIDEO_ID = "abcdefghijk";

  private ItemSamples() {}

  static ItemRequest singleChoice() {
    return new ItemRequest(
        ItemType.SINGLE_CHOICE,
        "Which one is a fruit?",
        "An apple grows on a tree.",
        new MediaAnchorRequest(VIDEO_ID, 1_000L, 5_000L),
        List.of(new ChoiceOptionRequest("a", "Apple"), new ChoiceOptionRequest("b", "Chair")),
        List.of("a"),
        null,
        null,
        null,
        null,
        null,
        null,
        null);
  }

  static ItemRequest multipleChoice() {
    return new ItemRequest(
        ItemType.MULTIPLE_CHOICE,
        "Which ones are fruits?",
        null,
        null,
        List.of(
            new ChoiceOptionRequest("a", "Apple"),
            new ChoiceOptionRequest("b", "Chair"),
            new ChoiceOptionRequest("c", "Pear")),
        List.of("a", "c"),
        null,
        null,
        null,
        null,
        null,
        null,
        null);
  }

  static ItemRequest trueFalse() {
    return new ItemRequest(
        ItemType.TRUE_FALSE,
        "Water boils at 100 degrees Celsius at sea level.",
        null,
        null,
        null,
        null,
        true,
        null,
        null,
        null,
        null,
        null,
        null);
  }

  static ItemRequest shortAnswer() {
    return new ItemRequest(
        ItemType.SHORT_ANSWER,
        "Greet someone in English.",
        null,
        null,
        null,
        null,
        null,
        List.of("Hello", "Hi there"),
        null,
        null,
        null,
        null,
        null);
  }

  static ItemRequest cloze() {
    return new ItemRequest(
        ItemType.CLOZE,
        "Fill in the blanks.",
        null,
        null,
        null,
        null,
        null,
        null,
        "I {{b1}} to {{b2}} every day.",
        List.of(
            new ClozeBlankRequest("b1", List.of("go", "walk")),
            new ClozeBlankRequest("b2", List.of("school"))),
        null,
        null,
        null);
  }

  static ItemRequest pair() {
    return new ItemRequest(
        ItemType.PAIR,
        "Match the words with their meanings.",
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        List.of(new PairEntryRequest("l1", "cat"), new PairEntryRequest("l2", "dog")),
        List.of(
            new PairEntryRequest("r1", "a pet that barks"),
            new PairEntryRequest("r2", "a pet that purrs")),
        List.of(new PairMatchRequest("l1", "r2"), new PairMatchRequest("l2", "r1")));
  }

  static List<ItemRequest> allTypes() {
    return List.of(singleChoice(), multipleChoice(), trueFalse(), shortAnswer(), cloze(), pair());
  }
}
