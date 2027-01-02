package io.trellis.assessment.domain.grading.policy;

import io.trellis.assessment.domain.grading.model.AnswerVerdict;
import io.trellis.assessment.domain.selfstudy.model.MockMark;
import java.util.List;

/**
 * One statement of a true/false group judged on its own, as a race asks them. The choice is "true"
 * or "false".
 */
public final class StatementMarking {
  public static final String TRUE = "true";
  public static final String FALSE = "false";

  private StatementMarking() {}

  public static AnswerVerdict mark(final boolean truth, final List<String> choiceIds) {
    final List<String> key = List.of(truth ? TRUE : FALSE);
    return new AnswerVerdict(key.equals(choiceIds) ? MockMark.CORRECT : MockMark.WRONG, key, null);
  }
}
