package io.trellis.assessment.domain.model;

import io.trellis.assessment.api.dto.ItemType;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.common.validation.Checks;
import java.util.List;

/**
 * The editable part of an item, valid by construction: the content and the key belong to the type.
 * It is built only from an {@link SubmittedItem} that passed {@code SubmittedItemRules}, so the
 * checks here are a second net, not the user-facing validation.
 */
public record ItemDefinition(
    ItemType type,
    String prompt,
    ItemContent content,
    AnswerKey answerKey,
    String explanation,
    MediaAnchor mediaAnchor) {

  /** Limits shared with the API contract. */
  public static final int PROMPT_MAX = 2_000;

  public static final int EXPLANATION_MAX = 2_000;
  public static final int OPTION_TEXT_MAX = 500;
  public static final int SIDE_TEXT_MAX = 300;
  public static final int ANSWER_MAX = 200;
  public static final int CLOZE_TEXT_MAX = 4_000;
  public static final int ID_MAX = 32;
  public static final int MIN_OPTIONS = 2;
  public static final int MAX_OPTIONS = 10;
  public static final int MIN_PAIRS = 2;
  public static final int MAX_PAIRS = 20;
  public static final int MAX_ACCEPTED_ANSWERS = 20;
  public static final int MAX_BLANKS = 20;
  public static final int VIDEO_ID_LENGTH = 11;

  public ItemDefinition {
    Checks.notNull(type, AssessmentMessages.Fields.TYPE);
    Checks.notBlank(prompt, AssessmentMessages.Fields.PROMPT);
    Checks.notNull(content, AssessmentMessages.Fields.CONTENT);
    Checks.notNull(answerKey, AssessmentMessages.Fields.ANSWER_KEY);
    Checks.state(matches(type, content, answerKey), AssessmentMessages.ITEM_KIND_MISMATCH);
  }

  /**
   * @param input an item that {@code SubmittedItemRules} accepted
   */
  public static ItemDefinition from(final SubmittedItem input) {
    final String prompt = input.prompt().strip();
    final String explanation = blankToNull(input.explanation());

    return switch (input.type()) {
      case SINGLE_CHOICE, MULTIPLE_CHOICE ->
          new ItemDefinition(
              input.type(),
              prompt,
              new ItemContent.Choice(stripOptions(input.options())),
              new AnswerKey.Choice(input.correctOptionIds()),
              explanation,
              input.mediaAnchor());
      case TRUE_FALSE ->
          new ItemDefinition(
              input.type(),
              prompt,
              new ItemContent.TrueFalse(),
              new AnswerKey.TrueFalse(input.statementIsTrue()),
              explanation,
              input.mediaAnchor());
      case SHORT_ANSWER ->
          new ItemDefinition(
              input.type(),
              prompt,
              new ItemContent.ShortAnswer(),
              new AnswerKey.ShortAnswer(stripAll(input.acceptedAnswers())),
              explanation,
              input.mediaAnchor());
      case CLOZE ->
          new ItemDefinition(
              input.type(),
              prompt,
              new ItemContent.Cloze(input.clozeText().strip()),
              new AnswerKey.Cloze(stripBlanks(input.blanks())),
              explanation,
              input.mediaAnchor());
      case PAIR ->
          new ItemDefinition(
              input.type(),
              prompt,
              new ItemContent.Pair(
                  stripSides(input.leftEntries()), stripSides(input.rightEntries())),
              new AnswerKey.Pair(input.matches()),
              explanation,
              input.mediaAnchor());
    };
  }

  private static boolean matches(
      final ItemType type, final ItemContent content, final AnswerKey answerKey) {
    return switch (type) {
      case SINGLE_CHOICE, MULTIPLE_CHOICE ->
          content instanceof ItemContent.Choice && answerKey instanceof AnswerKey.Choice;
      case TRUE_FALSE ->
          content instanceof ItemContent.TrueFalse && answerKey instanceof AnswerKey.TrueFalse;
      case SHORT_ANSWER ->
          content instanceof ItemContent.ShortAnswer && answerKey instanceof AnswerKey.ShortAnswer;
      case CLOZE -> content instanceof ItemContent.Cloze && answerKey instanceof AnswerKey.Cloze;
      case PAIR -> content instanceof ItemContent.Pair && answerKey instanceof AnswerKey.Pair;
    };
  }

  private static String blankToNull(final String text) {
    return text == null || text.isBlank() ? null : text.strip();
  }

  private static List<String> stripAll(final List<String> texts) {
    return texts.stream().map(String::strip).toList();
  }

  private static List<ChoiceOption> stripOptions(final List<ChoiceOption> options) {
    return options.stream().map(o -> new ChoiceOption(o.id(), o.text().strip())).toList();
  }

  private static List<PairEntry> stripSides(final List<PairEntry> sides) {
    return sides.stream().map(s -> new PairEntry(s.id(), s.text().strip())).toList();
  }

  private static List<ClozeBlank> stripBlanks(final List<ClozeBlank> blanks) {
    return blanks.stream().map(b -> new ClozeBlank(b.id(), stripAll(b.acceptedAnswers()))).toList();
  }
}
