package io.trellis.assessment.application.mapper;

import io.trellis.assessment.application.view.AnswerKeyView;
import io.trellis.assessment.application.view.ItemContentView;
import io.trellis.assessment.application.view.ItemSetSummaryView;
import io.trellis.assessment.application.view.ItemSetView;
import io.trellis.assessment.application.view.ItemSetWithItemsView;
import io.trellis.assessment.application.view.ItemView;
import io.trellis.assessment.application.view.ItemWithAnswerKeyView;
import io.trellis.assessment.application.view.MediaAnchorView;
import io.trellis.assessment.domain.model.AnswerKey;
import io.trellis.assessment.domain.model.Item;
import io.trellis.assessment.domain.model.ItemContent;
import io.trellis.assessment.domain.model.ItemDefinition;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.assessment.domain.model.MediaAnchor;
import java.util.List;

/**
 * Maps the item set aggregate and its items to their representations. The learner-safe {@link
 * ItemView} and the owner's {@link AnswerKeyView} are built by separate methods on purpose: a read
 * that has no business with a key never calls the second one.
 */
public final class ItemSetMapper {
  private ItemSetMapper() {}

  public static ItemSetView toItemSetView(final ItemSet set) {
    return new ItemSetView(
        set.id().toString(),
        set.details().title(),
        set.details().description(),
        set.details().tag(),
        set.version(),
        set.createdAt(),
        set.updatedAt());
  }

  public static ItemSetSummaryView toItemSetSummaryView(final ItemSet set) {
    return new ItemSetSummaryView(
        set.id().toString(),
        set.details().title(),
        set.details().description(),
        set.details().tag(),
        set.createdAt(),
        set.updatedAt());
  }

  public static ItemSetWithItemsView toItemSetWithItemsView(
      final ItemSet set, final List<ItemWithAnswerKeyView> items) {
    return new ItemSetWithItemsView(toItemSetView(set), items);
  }

  public static ItemWithAnswerKeyView toItemWithAnswerKeyView(final Item item) {
    return new ItemWithAnswerKeyView(
        toItemView(item),
        toAnswerKeyView(item.details().answerKey()),
        item.details().explanation());
  }

  public static ItemView toItemView(final Item item) {
    final ItemDefinition details = item.details();
    return new ItemView(
        item.id().toString(),
        item.position(),
        details.type(),
        details.prompt(),
        toContentView(details.content()),
        toMediaView(details.mediaAnchor()),
        item.version(),
        item.createdAt(),
        item.updatedAt());
  }

  public static AnswerKeyView toAnswerKeyView(final AnswerKey answerKey) {
    return switch (answerKey) {
      case AnswerKey.Choice key ->
          new AnswerKeyView(key.correctOptionIds(), null, null, null, null);
      case AnswerKey.TrueFalse key ->
          new AnswerKeyView(null, key.statementIsTrue(), null, null, null);
      case AnswerKey.ShortAnswer key ->
          new AnswerKeyView(null, null, key.acceptedAnswers(), null, null);
      case AnswerKey.Cloze key ->
          new AnswerKeyView(
              null,
              null,
              null,
              key.blanks().stream()
                  .map(b -> new AnswerKeyView.ClozeBlankView(b.id(), b.acceptedAnswers()))
                  .toList(),
              null);
      case AnswerKey.Pair key ->
          new AnswerKeyView(
              null,
              null,
              null,
              null,
              key.matches().stream()
                  .map(m -> new AnswerKeyView.PairMatchView(m.leftEntryId(), m.rightEntryId()))
                  .toList());
    };
  }

  private static ItemContentView toContentView(final ItemContent content) {
    return switch (content) {
      case ItemContent.Choice choice ->
          new ItemContentView(
              choice.options().stream()
                  .map(o -> new ItemContentView.ChoiceOptionView(o.id(), o.text()))
                  .toList(),
              null,
              null,
              null);
      case ItemContent.Cloze cloze -> new ItemContentView(null, cloze.text(), null, null);
      case ItemContent.Pair pair ->
          new ItemContentView(
              null,
              null,
              pair.left().stream()
                  .map(s -> new ItemContentView.PairEntryView(s.id(), s.text()))
                  .toList(),
              pair.right().stream()
                  .map(s -> new ItemContentView.PairEntryView(s.id(), s.text()))
                  .toList());
      case ItemContent.TrueFalse ignored -> new ItemContentView(null, null, null, null);
      case ItemContent.ShortAnswer ignored -> new ItemContentView(null, null, null, null);
    };
  }

  private static MediaAnchorView toMediaView(final MediaAnchor mediaAnchor) {
    return mediaAnchor == null
        ? null
        : new MediaAnchorView(mediaAnchor.videoId(), mediaAnchor.startMs(), mediaAnchor.endMs());
  }
}
