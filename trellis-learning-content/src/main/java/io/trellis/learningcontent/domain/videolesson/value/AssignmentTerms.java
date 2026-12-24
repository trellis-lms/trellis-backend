package io.trellis.learningcontent.domain.videolesson.value;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * What a teacher asks for when giving a lesson. Class ids and steps are kept once each, steps in
 * working order, and times at the precision the database stores.
 */
public record AssignmentTerms(
    List<String> classIds,
    Instant opensAt,
    Instant dueAt,
    List<LessonStep> steps,
    String quizRoundId) {
  public AssignmentTerms {
    classIds = classIds.stream().distinct().toList();
    steps = steps.stream().distinct().sorted().toList();
    opensAt = opensAt.truncatedTo(ChronoUnit.MICROS);
    dueAt = dueAt.truncatedTo(ChronoUnit.MICROS);
  }
}
