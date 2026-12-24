package io.trellis.assessment.domain.attempt.policy;

import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.question.model.ContentEntry;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.QuestionContent;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Whether an answer fits its question. Every type takes only its own part; leaving it empty clears
 * the answer. Matching may be partial, ordering names every item once or none.
 */
public final class AnswerRules {
  public static final int MAX_TEXT_CODE_POINTS = 20_000;

  private AnswerRules() {}

  public static boolean fits(final QuestionBody body, final AnswerResponse response) {
    final QuestionContent content = body.content();
    return onlyOwnPart(body, response)
        && switch (body.type()) {
          case SINGLE_CHOICE ->
              response.optionIds() == null
                  || response.optionIds().size() <= 1
                      && knownOnce(response.optionIds(), content.options());
          case MULTIPLE_CHOICE ->
              response.optionIds() == null || knownOnce(response.optionIds(), content.options());
          case TRUE_FALSE -> true;
          case TRUE_FALSE_GROUP ->
              response.statementAnswers() == null
                  || knownOnce(
                      idsOf(
                          response.statementAnswers(), AnswerResponse.StatementValue::statementId),
                      content.statements());
          case SHORT_ANSWER, ESSAY ->
              response.text() == null
                  || response.text().codePointCount(0, response.text().length())
                      <= MAX_TEXT_CODE_POINTS;
          case PAIR -> response.pairs() == null || pairsFit(response.pairs(), content);
          case ORDERING ->
              response.orderedIds() == null
                  || response.orderedIds().isEmpty()
                  || response.orderedIds().size() == content.items().size()
                      && knownOnce(response.orderedIds(), content.items());
        };
  }

  private static boolean onlyOwnPart(final QuestionBody body, final AnswerResponse response) {
    final List<Object> others =
        switch (body.type()) {
          case SINGLE_CHOICE, MULTIPLE_CHOICE -> others(response, response.optionIds());
          case TRUE_FALSE -> others(response, response.value());
          case TRUE_FALSE_GROUP -> others(response, response.statementAnswers());
          case SHORT_ANSWER, ESSAY -> others(response, response.text());
          case PAIR -> others(response, response.pairs());
          case ORDERING -> others(response, response.orderedIds());
        };
    return others.isEmpty();
  }

  /** The parts given beyond {@code own}. */
  private static List<Object> others(final AnswerResponse response, final Object own) {
    return Stream.of(
            response.optionIds(),
            response.value(),
            response.statementAnswers(),
            response.text(),
            response.pairs(),
            response.orderedIds())
        .filter(part -> part != null && part != own)
        .map(Object.class::cast)
        .toList();
  }

  private static boolean pairsFit(
      final List<AnswerResponse.PairChoice> pairs, final QuestionContent content) {
    final Set<String> rights = entryIds(content.rightEntries());
    return pairs.stream().allMatch(pair -> pair != null && rights.contains(pair.rightId()))
        && knownOnce(idsOf(pairs, AnswerResponse.PairChoice::leftId), content.leftEntries());
  }

  private static <T> List<String> idsOf(final List<T> parts, final Function<T, String> id) {
    return parts.stream().map(part -> part == null ? null : id.apply(part)).toList();
  }

  private static boolean knownOnce(final List<String> ids, final List<ContentEntry> entries) {
    final Set<String> known = entryIds(entries);
    final Set<String> seen = new HashSet<>();
    return ids.stream().allMatch(id -> Objects.nonNull(id) && known.contains(id) && seen.add(id));
  }

  private static Set<String> entryIds(final List<ContentEntry> entries) {
    return entries.stream().map(ContentEntry::id).collect(Collectors.toSet());
  }
}
