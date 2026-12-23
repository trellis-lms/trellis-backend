package io.trellis.assessment.domain.question.policy;

import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentMessages.Fields;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.domain.question.model.ContentEntry;
import io.trellis.assessment.domain.question.model.PairMatch;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.StatementAnswer;
import io.trellis.common.validation.Violations;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** The rules of each question type, shared by the question bank and the exam. */
public final class QuestionBodyRules {
  private static final int MIN_ENTRIES = 2;
  private static final int MAX_ENTRIES = 6;
  private static final int MAX_ACCEPTED_ANSWERS = 10;
  private static final int MAX_PROMPT = 10_000;
  private static final int MAX_EXPLANATION = 10_000;
  private static final int MAX_ENTRY_TEXT = 2_000;
  private static final int MAX_LABEL = 120;
  private static final int MAX_LANGUAGE = 16;
  private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,32}");

  private QuestionBodyRules() {}

  /**
   * @param prefix put before every field name, so a caller can say which question of many is wrong
   */
  public static void check(
      final QuestionBody body, final String prefix, final Violations violations) {
    final Checker checker = new Checker(prefix, violations);
    if (body.type() == null) {
      checker.required(Fields.TYPE);
      return;
    }
    checker.text(Fields.PROMPT, body.prompt(), MAX_PROMPT, true);
    checker.text(Fields.EXPLANATION, body.explanation(), MAX_EXPLANATION, false);
    checker.text(Fields.SUBJECT, body.subject(), MAX_LABEL, false);
    checker.text(Fields.TOPIC, body.topic(), MAX_LABEL, false);
    checker.text(Fields.LANGUAGE, body.language(), MAX_LANGUAGE, false);
    checker.unused(body);
    switch (body.type()) {
      case SINGLE_CHOICE, MULTIPLE_CHOICE -> checker.choices(body);
      case TRUE_FALSE -> {
        if (body.answerKey().correct() == null) {
          checker.required(Fields.CORRECT);
        }
      }
      case TRUE_FALSE_GROUP -> checker.statements(body);
      case SHORT_ANSWER -> checker.acceptedAnswers(body.answerKey().acceptedAnswers());
      case PAIR -> checker.pairs(body);
      case ORDERING -> checker.ordering(body);
      case ESSAY -> {
        // Graded by hand: it has no content or key to check.
      }
    }
  }

  private record Checker(String prefix, Violations violations) {

    void add(final String field, final String code, final String message, final Object... args) {
      violations.add(prefix + field, code, message.formatted(args));
    }

    void required(final String field) {
      add(field, AssessmentViolationCodes.REQUIRED, AssessmentMessages.FIELD_REQUIRED, field);
    }

    void text(final String field, final String value, final int max, final boolean mandatory) {
      if (value == null || value.isEmpty()) {
        if (mandatory) {
          required(field);
        }
        return;
      }
      if (value.length() > max) {
        add(
            field,
            AssessmentViolationCodes.TOO_LONG,
            AssessmentMessages.FIELD_TOO_LONG,
            field,
            max);
      }
    }

    /** A part of the content or key the type does not use must be empty. */
    void unused(final QuestionBody body) {
      final QuestionType type = body.type();
      final boolean choice =
          type == QuestionType.SINGLE_CHOICE || type == QuestionType.MULTIPLE_CHOICE;
      empty(Fields.OPTIONS, body.content().options(), choice);
      empty(Fields.CORRECT_OPTION_IDS, body.answerKey().correctOptionIds(), choice);
      empty(Fields.STATEMENTS, body.content().statements(), type == QuestionType.TRUE_FALSE_GROUP);
      empty(
          Fields.STATEMENT_ANSWERS,
          body.answerKey().statementAnswers(),
          type == QuestionType.TRUE_FALSE_GROUP);
      empty(Fields.LEFT_ENTRIES, body.content().leftEntries(), type == QuestionType.PAIR);
      empty(Fields.RIGHT_ENTRIES, body.content().rightEntries(), type == QuestionType.PAIR);
      empty(Fields.PAIRS, body.answerKey().pairs(), type == QuestionType.PAIR);
      empty(Fields.ITEMS, body.content().items(), type == QuestionType.ORDERING);
      empty(Fields.ORDER, body.answerKey().order(), type == QuestionType.ORDERING);
      empty(
          Fields.ACCEPTED_ANSWERS,
          body.answerKey().acceptedAnswers(),
          type == QuestionType.SHORT_ANSWER);
      if (type != QuestionType.TRUE_FALSE && body.answerKey().correct() != null) {
        notAllowed(Fields.CORRECT);
      }
    }

    private void empty(final String field, final List<?> values, final boolean used) {
      if (!used && !values.isEmpty()) {
        notAllowed(field);
      }
    }

    private void notAllowed(final String field) {
      add(field, AssessmentViolationCodes.NOT_ALLOWED, AssessmentMessages.FIELD_NOT_ALLOWED, field);
    }

    /** 2 to 6 entries with distinct ids and distinct texts; returns their ids. */
    Set<String> entries(final String field, final List<ContentEntry> entries) {
      count(field, entries.size(), MIN_ENTRIES, MAX_ENTRIES);
      final Set<String> ids = new HashSet<>();
      final Set<String> texts = new HashSet<>();
      for (final ContentEntry entry : entries) {
        if (entry.id() == null || !ID.matcher(entry.id()).matches()) {
          add(field, AssessmentViolationCodes.INVALID_ID, AssessmentMessages.ID_INVALID, field);
        } else if (!ids.add(entry.id())) {
          add(field, AssessmentViolationCodes.DUPLICATE, AssessmentMessages.ID_DUPLICATE, field);
        }
        text(field, entry.text(), MAX_ENTRY_TEXT, true);
        if (!entry.text().isEmpty() && !texts.add(entry.text())) {
          add(field, AssessmentViolationCodes.DUPLICATE, AssessmentMessages.TEXT_DUPLICATE, field);
        }
      }
      return ids;
    }

    private void count(final String field, final int size, final int min, final int max) {
      if (size < min || size > max) {
        add(
            field,
            AssessmentViolationCodes.COUNT,
            AssessmentMessages.FIELD_COUNT_OUT_OF_RANGE,
            field,
            min,
            max);
      }
    }

    void choices(final QuestionBody body) {
      final Set<String> ids = entries(Fields.OPTIONS, body.content().options());
      final List<String> correct = body.answerKey().correctOptionIds();
      if (body.type() == QuestionType.SINGLE_CHOICE && correct.size() != 1) {
        answerKey(Fields.CORRECT_OPTION_IDS, AssessmentMessages.SINGLE_CORRECT_REQUIRED);
      }
      if (body.type() == QuestionType.MULTIPLE_CHOICE && correct.isEmpty()) {
        answerKey(Fields.CORRECT_OPTION_IDS, AssessmentMessages.CORRECT_ANSWER_REQUIRED);
      }
      known(Fields.CORRECT_OPTION_IDS, correct, ids);
    }

    private void known(
        final String field, final Collection<String> references, final Set<String> ids) {
      if (new HashSet<>(references).size() != references.size()) {
        add(field, AssessmentViolationCodes.DUPLICATE, AssessmentMessages.ID_DUPLICATE, field);
      }
      if (!ids.containsAll(references)) {
        add(field, AssessmentViolationCodes.UNKNOWN_ID, AssessmentMessages.ID_UNKNOWN, field);
      }
    }

    private void answerKey(final String field, final String message) {
      add(field, AssessmentViolationCodes.ANSWER_KEY, message, field);
    }

    void statements(final QuestionBody body) {
      final Set<String> ids = entries(Fields.STATEMENTS, body.content().statements());
      final List<String> answered =
          body.answerKey().statementAnswers().stream().map(StatementAnswer::statementId).toList();
      if (answered.size() != ids.size() || !new HashSet<>(answered).equals(ids)) {
        answerKey(Fields.STATEMENT_ANSWERS, AssessmentMessages.STATEMENTS_MISMATCH);
      }
    }

    void acceptedAnswers(final List<String> answers) {
      count(Fields.ACCEPTED_ANSWERS, answers.size(), 1, MAX_ACCEPTED_ANSWERS);
      answers.forEach(answer -> text(Fields.ACCEPTED_ANSWERS, answer, MAX_ENTRY_TEXT, true));
      if (new HashSet<>(answers).size() != answers.size()) {
        add(
            Fields.ACCEPTED_ANSWERS,
            AssessmentViolationCodes.DUPLICATE,
            AssessmentMessages.TEXT_DUPLICATE,
            Fields.ACCEPTED_ANSWERS);
      }
    }

    void pairs(final QuestionBody body) {
      final Set<String> left = entries(Fields.LEFT_ENTRIES, body.content().leftEntries());
      final Set<String> right = entries(Fields.RIGHT_ENTRIES, body.content().rightEntries());
      final List<PairMatch> pairs = body.answerKey().pairs();
      final Set<String> matchedLeft = new HashSet<>();
      final Set<String> matchedRight = new HashSet<>();
      pairs.forEach(
          pair -> {
            matchedLeft.add(pair.leftId());
            matchedRight.add(pair.rightId());
          });
      if (left.size() != right.size()
          || pairs.size() != left.size()
          || !matchedLeft.equals(left)
          || !matchedRight.equals(right)) {
        answerKey(Fields.PAIRS, AssessmentMessages.PAIRS_MISMATCH);
      }
    }

    void ordering(final QuestionBody body) {
      final Set<String> ids = entries(Fields.ITEMS, body.content().items());
      final List<String> order = body.answerKey().order();
      if (order.size() != ids.size() || !new HashSet<>(order).equals(ids)) {
        answerKey(Fields.ORDER, AssessmentMessages.ORDER_MISMATCH);
      }
    }
  }
}
