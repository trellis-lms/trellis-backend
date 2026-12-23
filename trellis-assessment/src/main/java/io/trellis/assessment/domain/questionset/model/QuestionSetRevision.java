package io.trellis.assessment.domain.questionset.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** One saved exam, never changed. Its id is null until stored. */
public record QuestionSetRevision(
    Long id,
    Long questionSetId,
    int number,
    String title,
    String description,
    String subject,
    String essayRubricLabel,
    List<String> sectionTitles,
    int questionCount,
    BigDecimal totalPoints,
    Instant createdAt) {
  public QuestionSetRevision {
    sectionTitles = List.copyOf(sectionTitles);
  }
}
