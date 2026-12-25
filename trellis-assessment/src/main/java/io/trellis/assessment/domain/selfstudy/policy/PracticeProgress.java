package io.trellis.assessment.domain.selfstudy.policy;

import io.trellis.assessment.api.dto.PracticeQuestionState;
import io.trellis.assessment.domain.selfstudy.model.PracticeQuestion;
import io.trellis.assessment.domain.selfstudy.model.QuestionRecord;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Where the questions a set holds now stand. Turns of questions since edited or removed count for
 * nothing.
 */
public final class PracticeProgress {
  private final Map<String, QuestionRecord> records;
  private final List<PracticeQuestion> questions;

  public record Missed(String questionId, int misses) {}

  public PracticeProgress(
      final List<PracticeQuestion> questions, final List<QuestionRecord> records) {
    this.questions = List.copyOf(questions);
    this.records =
        records.stream().collect(Collectors.toMap(QuestionRecord::questionId, Function.identity()));
  }

  public PracticeQuestionState stateOf(final String questionId) {
    final QuestionRecord record = records.get(questionId);
    if (record == null) {
      return PracticeQuestionState.NEW;
    }
    return record.latestKnown() ? PracticeQuestionState.KNOWN : PracticeQuestionState.MISSED;
  }

  public int total() {
    return questions.size();
  }

  public int mastered() {
    return (int)
        questions.stream()
            .filter(question -> stateOf(question.id()) == PracticeQuestionState.KNOWN)
            .count();
  }

  /** Questions still missed on their latest turn, the most missed first, then in set order. */
  public List<Missed> weak() {
    return questions.stream()
        .filter(question -> stateOf(question.id()) == PracticeQuestionState.MISSED)
        .map(question -> new Missed(question.id(), records.get(question.id()).misses()))
        .sorted(Comparator.comparingInt(Missed::misses).reversed())
        .toList();
  }
}
