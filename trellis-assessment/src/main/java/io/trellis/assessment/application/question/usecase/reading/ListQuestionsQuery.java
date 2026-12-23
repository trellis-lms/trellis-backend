package io.trellis.assessment.application.question.usecase.reading;

import io.trellis.assessment.api.dto.QuestionDifficulty;
import io.trellis.assessment.api.dto.QuestionType;

public record ListQuestionsQuery(
    int first,
    String after,
    String bankId,
    String q,
    QuestionType type,
    QuestionDifficulty difficulty,
    String subject,
    String topic) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = 100;

  public ListQuestionsQuery {
    first = Math.clamp(first, 1, MAX_FIRST);
  }
}
