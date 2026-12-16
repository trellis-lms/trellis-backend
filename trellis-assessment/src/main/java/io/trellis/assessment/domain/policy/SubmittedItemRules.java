package io.trellis.assessment.domain.policy;

import io.trellis.assessment.api.dto.ItemType;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentMessages.Fields;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.domain.model.ChoiceOption;
import io.trellis.assessment.domain.model.ClozeBlank;
import io.trellis.assessment.domain.model.ItemDefinition;
import io.trellis.assessment.domain.model.MediaAnchor;
import io.trellis.assessment.domain.model.PairEntry;
import io.trellis.assessment.domain.model.PairMatch;
import io.trellis.assessment.domain.model.SubmittedItem;
import io.trellis.common.validation.Violations;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Every rule of an item, per type. They report a violation instead of throwing so the author gets
 * all of them at once, each with the path of the field that broke it ({@code options[1].id}). Bean
 * Validation on the request only pins the shape; these rules are the contract for every caller.
 */
public final class SubmittedItemRules {
  private static final Pattern ID =
      Pattern.compile("[A-Za-z0-9_-]{1," + ItemDefinition.ID_MAX + "}");
  private static final Pattern VIDEO_ID =
      Pattern.compile("[A-Za-z0-9_-]{" + ItemDefinition.VIDEO_ID_LENGTH + "}");
  private static final Pattern BLANK_MARKER =
      Pattern.compile("\\{\\{([A-Za-z0-9_-]{1," + ItemDefinition.ID_MAX + "})}}");

  private SubmittedItemRules() {}

  public static void collectViolations(final SubmittedItem input, final Violations violations) {
    checkText(violations, Fields.PROMPT, input.prompt(), ItemDefinition.PROMPT_MAX);
    if (input.explanation() != null) {
      violations.check(
          input.explanation().length() <= ItemDefinition.EXPLANATION_MAX,
          Fields.EXPLANATION,
          AssessmentViolationCodes.TOO_LONG,
          AssessmentMessages.FIELD_TOO_LONG.formatted(
              Fields.EXPLANATION, ItemDefinition.EXPLANATION_MAX));
    }
    checkMedia(input.mediaAnchor(), violations);

    final ItemType type = input.type();
    if (type == null) {
      violations.add(
          Fields.TYPE,
          AssessmentViolationCodes.REQUIRED,
          AssessmentMessages.FIELD_REQUIRED.formatted(Fields.TYPE));
      return;
    }

    rejectForeignMembers(input, violations);
    switch (type) {
      case SINGLE_CHOICE -> checkChoice(input, violations, true);
      case MULTIPLE_CHOICE -> checkChoice(input, violations, false);
      case TRUE_FALSE -> checkTrueFalse(input, violations);
      case SHORT_ANSWER ->
          checkAnswers(violations, Fields.ACCEPTED_ANSWERS, input.acceptedAnswers());
      case CLOZE -> checkCloze(input, violations);
      case PAIR -> checkPair(input, violations);
    }
  }

  private static void checkMedia(final MediaAnchor mediaAnchor, final Violations violations) {
    if (mediaAnchor == null) {
      return;
    }
    violations.check(
        mediaAnchor.videoId() != null && VIDEO_ID.matcher(mediaAnchor.videoId()).matches(),
        Fields.MEDIA_ANCHOR_VIDEO_ID,
        AssessmentViolationCodes.INVALID_VIDEO_ID,
        AssessmentMessages.VIDEO_ID_INVALID.formatted(Fields.MEDIA_ANCHOR_VIDEO_ID));
    violations.check(
        mediaAnchor.startMs() >= 0 && mediaAnchor.endMs() > mediaAnchor.startMs(),
        Fields.MEDIA_ANCHOR,
        AssessmentViolationCodes.INVALID_RANGE,
        AssessmentMessages.MEDIA_RANGE_INVALID.formatted(Fields.MEDIA_ANCHOR));
  }

  private static void rejectForeignMembers(final SubmittedItem input, final Violations violations) {
    final ItemType type = input.type();
    final boolean choice = type == ItemType.SINGLE_CHOICE || type == ItemType.MULTIPLE_CHOICE;
    rejectUnless(violations, choice, Fields.OPTIONS, hasEntries(input.options()));
    rejectUnless(
        violations, choice, Fields.CORRECT_OPTION_IDS, hasEntries(input.correctOptionIds()));
    rejectUnless(
        violations,
        type == ItemType.TRUE_FALSE,
        Fields.STATEMENT_IS_TRUE,
        input.statementIsTrue() != null);
    rejectUnless(
        violations,
        type == ItemType.SHORT_ANSWER,
        Fields.ACCEPTED_ANSWERS,
        hasEntries(input.acceptedAnswers()));
    rejectUnless(violations, type == ItemType.CLOZE, Fields.CLOZE_TEXT, input.clozeText() != null);
    rejectUnless(violations, type == ItemType.CLOZE, Fields.BLANKS, hasEntries(input.blanks()));
    rejectUnless(
        violations, type == ItemType.PAIR, Fields.LEFT_ENTRIES, hasEntries(input.leftEntries()));
    rejectUnless(
        violations, type == ItemType.PAIR, Fields.RIGHT_ENTRIES, hasEntries(input.rightEntries()));
    rejectUnless(violations, type == ItemType.PAIR, Fields.MATCHES, hasEntries(input.matches()));
  }

  private static void rejectUnless(
      final Violations violations,
      final boolean allowed,
      final String field,
      final boolean present) {
    violations.check(
        allowed || !present,
        field,
        AssessmentViolationCodes.NOT_ALLOWED,
        AssessmentMessages.FIELD_NOT_ALLOWED.formatted(field));
  }

  private static void checkChoice(
      final SubmittedItem input, final Violations violations, final boolean single) {
    final Set<String> optionIds = new HashSet<>();
    final List<ChoiceOption> options = input.options();
    if (options == null) {
      required(violations, Fields.OPTIONS);
    } else {
      checkCount(
          violations,
          Fields.OPTIONS,
          options.size(),
          ItemDefinition.MIN_OPTIONS,
          ItemDefinition.MAX_OPTIONS);
      for (int index = 0; index < options.size(); index++) {
        final ChoiceOption option = options.get(index);
        final String at = Fields.OPTIONS + "[" + index + "]";
        if (option == null) {
          required(violations, at);
          continue;
        }
        checkId(violations, at + "." + Fields.ID, option.id(), optionIds);
        checkLine(
            violations, at + "." + Fields.TEXT, option.text(), ItemDefinition.OPTION_TEXT_MAX);
      }
    }

    final List<String> correctIds = input.correctOptionIds();
    if (!hasEntries(correctIds)) {
      violations.add(
          Fields.CORRECT_OPTION_IDS,
          AssessmentViolationCodes.CORRECT_ANSWER_REQUIRED,
          AssessmentMessages.CORRECT_ANSWER_REQUIRED.formatted(Fields.CORRECT_OPTION_IDS));
      return;
    }

    violations.check(
        !single || correctIds.size() == 1,
        Fields.CORRECT_OPTION_IDS,
        AssessmentViolationCodes.SINGLE_CORRECT_REQUIRED,
        AssessmentMessages.SINGLE_CORRECT_REQUIRED.formatted(Fields.CORRECT_OPTION_IDS));
    final Set<String> seen = new HashSet<>();
    for (int index = 0; index < correctIds.size(); index++) {
      final String id = correctIds.get(index);
      final String at = Fields.CORRECT_OPTION_IDS + "[" + index + "]";
      if (id == null || !optionIds.contains(id)) {
        violations.add(
            at, AssessmentViolationCodes.UNKNOWN_ID, AssessmentMessages.ID_UNKNOWN.formatted(at));
      } else if (!seen.add(id)) {
        violations.add(
            at,
            AssessmentViolationCodes.DUPLICATE_ID,
            AssessmentMessages.ID_DUPLICATE.formatted(at));
      }
    }
  }

  private static void checkTrueFalse(final SubmittedItem input, final Violations violations) {
    violations.check(
        input.statementIsTrue() != null,
        Fields.STATEMENT_IS_TRUE,
        AssessmentViolationCodes.CORRECT_ANSWER_REQUIRED,
        AssessmentMessages.CORRECT_ANSWER_REQUIRED.formatted(Fields.STATEMENT_IS_TRUE));
  }

  /** The accepted answers of a short answer item or of one blank. */
  private static void checkAnswers(
      final Violations violations, final String field, final List<String> answers) {
    if (!hasEntries(answers)) {
      violations.add(
          field,
          AssessmentViolationCodes.CORRECT_ANSWER_REQUIRED,
          AssessmentMessages.CORRECT_ANSWER_REQUIRED.formatted(field));
      return;
    }

    checkCount(violations, field, answers.size(), 1, ItemDefinition.MAX_ACCEPTED_ANSWERS);
    final Set<String> normalized = new HashSet<>();
    for (int index = 0; index < answers.size(); index++) {
      final String answer = answers.get(index);
      final String at = field + "[" + index + "]";
      if (!checkLine(violations, at, answer, ItemDefinition.ANSWER_MAX)) {
        continue;
      }
      violations.check(
          normalized.add(AnswerNormalizer.normalize(answer)),
          at,
          AssessmentViolationCodes.DUPLICATE_ANSWER,
          AssessmentMessages.ANSWER_DUPLICATE.formatted(at));
    }
  }

  private static void checkCloze(final SubmittedItem input, final Violations violations) {
    final String text = input.clozeText();
    final Set<String> markerIds = new LinkedHashSet<>();
    if (checkText(violations, Fields.CLOZE_TEXT, text, ItemDefinition.CLOZE_TEXT_MAX)) {
      final Matcher marker = BLANK_MARKER.matcher(text);
      while (marker.find()) {
        violations.check(
            markerIds.add(marker.group(1)),
            Fields.CLOZE_TEXT,
            AssessmentViolationCodes.DUPLICATE_ID,
            AssessmentMessages.ID_DUPLICATE.formatted(Fields.CLOZE_TEXT));
      }
      violations.check(
          !markerIds.isEmpty(),
          Fields.CLOZE_TEXT,
          AssessmentViolationCodes.BLANK_MARKER_MISMATCH,
          AssessmentMessages.BLANK_MARKER_MISSING.formatted(Fields.CLOZE_TEXT));
    }

    final List<ClozeBlank> blanks = input.blanks();
    if (!hasEntries(blanks)) {
      violations.add(
          Fields.BLANKS,
          AssessmentViolationCodes.CORRECT_ANSWER_REQUIRED,
          AssessmentMessages.CORRECT_ANSWER_REQUIRED.formatted(Fields.BLANKS));
      return;
    }

    checkCount(violations, Fields.BLANKS, blanks.size(), 1, ItemDefinition.MAX_BLANKS);
    final Set<String> blankIds = new HashSet<>();
    for (int index = 0; index < blanks.size(); index++) {
      final ClozeBlank blank = blanks.get(index);
      final String at = Fields.BLANKS + "[" + index + "]";
      if (blank == null) {
        required(violations, at);
        continue;
      }
      checkId(violations, at + "." + Fields.ID, blank.id(), blankIds);
      checkAnswers(violations, at + "." + Fields.ACCEPTED_ANSWERS, blank.acceptedAnswers());
    }
    violations.check(
        markerIds.isEmpty() || markerIds.equals(blankIds),
        Fields.BLANKS,
        AssessmentViolationCodes.BLANK_MARKER_MISMATCH,
        AssessmentMessages.BLANK_MARKERS_MISMATCH.formatted(Fields.BLANKS));
  }

  private static void checkPair(final SubmittedItem input, final Violations violations) {
    final Set<String> leftIds = new HashSet<>();
    final Set<String> rightIds = new HashSet<>();
    checkSides(violations, Fields.LEFT_ENTRIES, input.leftEntries(), leftIds);
    checkSides(violations, Fields.RIGHT_ENTRIES, input.rightEntries(), rightIds);

    final List<PairMatch> matches = input.matches();
    if (!hasEntries(matches)) {
      violations.add(
          Fields.MATCHES,
          AssessmentViolationCodes.CORRECT_ANSWER_REQUIRED,
          AssessmentMessages.CORRECT_ANSWER_REQUIRED.formatted(Fields.MATCHES));
      return;
    }

    final Set<String> matchedLeft = new HashSet<>();
    final Set<String> matchedRight = new HashSet<>();
    for (int index = 0; index < matches.size(); index++) {
      final PairMatch match = matches.get(index);
      final String at = Fields.MATCHES + "[" + index + "]";
      if (match == null) {
        required(violations, at);
        continue;
      }
      checkMatchedId(
          violations, at + "." + Fields.LEFT_ENTRY_ID, match.leftEntryId(), leftIds, matchedLeft);
      checkMatchedId(
          violations,
          at + "." + Fields.RIGHT_ENTRY_ID,
          match.rightEntryId(),
          rightIds,
          matchedRight);
    }
    violations.check(
        matchedLeft.size() == leftIds.size() && matchedRight.size() == rightIds.size(),
        Fields.MATCHES,
        AssessmentViolationCodes.PAIR_NOT_MATCHED_ONCE,
        AssessmentMessages.PAIR_NOT_MATCHED_ONCE);
  }

  private static void checkSides(
      final Violations violations,
      final String field,
      final List<PairEntry> sides,
      final Set<String> ids) {
    if (sides == null) {
      required(violations, field);
      return;
    }

    checkCount(violations, field, sides.size(), ItemDefinition.MIN_PAIRS, ItemDefinition.MAX_PAIRS);
    for (int index = 0; index < sides.size(); index++) {
      final PairEntry side = sides.get(index);
      final String at = field + "[" + index + "]";
      if (side == null) {
        required(violations, at);
        continue;
      }
      checkId(violations, at + "." + Fields.ID, side.id(), ids);
      checkLine(violations, at + "." + Fields.TEXT, side.text(), ItemDefinition.SIDE_TEXT_MAX);
    }
  }

  private static void checkMatchedId(
      final Violations violations,
      final String field,
      final String id,
      final Set<String> known,
      final Set<String> matched) {
    if (id == null || !known.contains(id)) {
      violations.add(
          field,
          AssessmentViolationCodes.UNKNOWN_ID,
          AssessmentMessages.ID_UNKNOWN.formatted(field));
    } else {
      violations.check(
          matched.add(id),
          field,
          AssessmentViolationCodes.DUPLICATE_ID,
          AssessmentMessages.ID_DUPLICATE.formatted(field));
    }
  }

  private static void checkId(
      final Violations violations, final String field, final String id, final Set<String> seen) {
    if (id == null || !ID.matcher(id).matches()) {
      violations.add(
          field,
          AssessmentViolationCodes.INVALID_ID,
          AssessmentMessages.ID_INVALID.formatted(field));
      return;
    }
    violations.check(
        seen.add(id),
        field,
        AssessmentViolationCodes.DUPLICATE_ID,
        AssessmentMessages.ID_DUPLICATE.formatted(field));
  }

  private static void checkCount(
      final Violations violations,
      final String field,
      final int size,
      final int min,
      final int max) {
    violations.check(
        size >= min && size <= max,
        field,
        AssessmentViolationCodes.COUNT_OUT_OF_RANGE,
        AssessmentMessages.FIELD_COUNT_OUT_OF_RANGE.formatted(field, min, max));
  }

  /** A required text of at most {@code max} characters; true when it is usable. */
  private static boolean checkText(
      final Violations violations, final String field, final String text, final int max) {
    if (text == null || text.isBlank()) {
      required(violations, field);
      return false;
    }
    if (text.length() > max) {
      violations.add(
          field,
          AssessmentViolationCodes.TOO_LONG,
          AssessmentMessages.FIELD_TOO_LONG.formatted(field, max));
      return false;
    }
    return true;
  }

  /** Like {@link #checkText} for text shown on one line, such as an option or an answer. */
  private static boolean checkLine(
      final Violations violations, final String field, final String text, final int max) {
    if (!checkText(violations, field, text, max)) {
      return false;
    }
    if (text.chars().anyMatch(Character::isISOControl)) {
      violations.add(
          field,
          AssessmentViolationCodes.CONTROL_CHARACTERS,
          AssessmentMessages.FIELD_SINGLE_LINE.formatted(field));
      return false;
    }
    return true;
  }

  private static void required(final Violations violations, final String field) {
    violations.add(
        field,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.FIELD_REQUIRED.formatted(field));
  }

  private static boolean hasEntries(final List<?> entries) {
    return entries != null && !entries.isEmpty();
  }
}
