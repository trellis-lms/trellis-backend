package io.trellis.assessment.domain.livechallenge.policy;

import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.api.dto.StatementScoring;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.grading.model.Share;
import io.trellis.assessment.domain.grading.policy.ObjectiveMarking;
import io.trellis.assessment.domain.question.model.ContentEntry;
import io.trellis.assessment.domain.question.model.QuestionBody;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * What a room does with a question: which types it can ask, which choices an answer may name and
 * whether they are right. A true/false question has the choices {@code true} and {@code false}.
 */
public final class LiveQuestions {
  private static final Set<QuestionType> ASKABLE =
      Set.of(QuestionType.SINGLE_CHOICE, QuestionType.MULTIPLE_CHOICE, QuestionType.TRUE_FALSE);

  private static final List<String> TRUTH_CHOICES =
      List.of(Boolean.TRUE.toString(), Boolean.FALSE.toString());

  private LiveQuestions() {}

  public static boolean askable(final QuestionBody body) {
    return body != null && ASKABLE.contains(body.type());
  }

  /** The ids an answer may name, in the order everybody sees them. */
  public static List<String> choiceIds(final QuestionBody body) {
    return body.type() == QuestionType.TRUE_FALSE
        ? TRUTH_CHOICES
        : body.content().options().stream().map(ContentEntry::id).toList();
  }

  public static List<String> correctChoices(final QuestionBody body) {
    if (body.type() != QuestionType.TRUE_FALSE) {
      return body.answerKey().correctOptionIds();
    }
    return body.answerKey().correct() == null
        ? List.of()
        : List.of(body.answerKey().correct().toString());
  }

  public static boolean fits(final QuestionBody body, final List<String> choices) {
    if (choices == null || choices.isEmpty() || choices.stream().anyMatch(Objects::isNull)) {
      return false;
    }
    final Set<String> distinct = new HashSet<>(choices);
    if (distinct.size() != choices.size() || !choiceIds(body).containsAll(distinct)) {
      return false;
    }
    return body.type() == QuestionType.MULTIPLE_CHOICE || choices.size() == 1;
  }

  /** Multiple choice is all right or nothing. */
  public static boolean correct(final QuestionBody body, final List<String> choices) {
    final AnswerResponse response =
        body.type() == QuestionType.TRUE_FALSE
            ? new AnswerResponse(null, Boolean.valueOf(choices.getFirst()), null, null, null, null)
            : new AnswerResponse(choices, null, null, null, null, null);
    return ObjectiveMarking.mark(body, response, StatementScoring.ALL_OR_NOTHING)
        .map(Share.FULL::equals)
        .orElse(false);
  }
}
