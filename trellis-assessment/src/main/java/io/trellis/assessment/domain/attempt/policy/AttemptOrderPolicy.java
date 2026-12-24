package io.trellis.assessment.domain.attempt.policy;

import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.domain.attempt.model.AttemptOrder;
import io.trellis.assessment.domain.question.model.ContentEntry;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.common.random.SeededShuffle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The order of one new attempt. Questions move inside their section, sections stay; only the
 * options of choice questions move. The seeds are the web's, so both show the same paper.
 */
public final class AttemptOrderPolicy {
  private static final String QUESTION_SEED = "%d:questions:%d";
  private static final String OPTION_SEED = "%d:options:%d";
  private static final Set<QuestionType> SHUFFLED_OPTIONS =
      Set.of(QuestionType.SINGLE_CHOICE, QuestionType.MULTIPLE_CHOICE);

  private AttemptOrderPolicy() {}

  /** One question of the paper, in the paper's order. */
  public record Slot(int sectionPosition, Long questionRevisionId, QuestionBody body) {}

  public static AttemptOrder choose(
      final Long attemptId,
      final List<Slot> paper,
      final boolean shuffleQuestions,
      final boolean shuffleOptions) {
    return new AttemptOrder(
        shuffleQuestions ? questions(attemptId, paper) : null,
        shuffleOptions ? options(attemptId, paper) : null);
  }

  private static List<String> questions(final Long attemptId, final List<Slot> paper) {
    final Map<Integer, List<String>> sections = new LinkedHashMap<>();
    paper.forEach(
        slot ->
            sections
                .computeIfAbsent(slot.sectionPosition(), position -> new ArrayList<>())
                .add(slot.questionRevisionId().toString()));
    return sections.entrySet().stream()
        .flatMap(
            section ->
                SeededShuffle.shuffled(
                    QUESTION_SEED.formatted(attemptId, section.getKey()), section.getValue())
                    .stream())
        .toList();
  }

  private static Map<String, List<String>> options(final Long attemptId, final List<Slot> paper) {
    final Map<String, List<String>> options = new LinkedHashMap<>();
    for (final Slot slot : paper) {
      final List<ContentEntry> entries = slot.body().content().options();
      if (!SHUFFLED_OPTIONS.contains(slot.body().type()) || entries.size() < 2) {
        continue;
      }
      options.put(
          slot.questionRevisionId().toString(),
          SeededShuffle.shuffled(
              OPTION_SEED.formatted(attemptId, slot.questionRevisionId()),
              entries.stream().map(ContentEntry::id).toList()));
    }
    return options;
  }
}
