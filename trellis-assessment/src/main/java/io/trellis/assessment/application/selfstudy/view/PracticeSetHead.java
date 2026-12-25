package io.trellis.assessment.application.selfstudy.view;

import java.time.Instant;
import java.util.List;

/** A row of the list before its progress is filled in. */
public record PracticeSetHead(
    Long id,
    String title,
    String subject,
    List<String> questionIds,
    Instant updatedAt,
    Instant lastPractisedAt,
    Integer bestScore) {
  public PracticeSetHead {
    questionIds = List.copyOf(questionIds);
  }
}
