package io.trellis.learningcontent.domain.answer.model;

import java.util.List;

/** The units of the original and of the answer, and the steps that pair them. */
public record Alignment(
    List<AnswerUnit> expected, List<AnswerUnit> given, List<AlignmentStep> steps) {
  public Alignment {
    expected = List.copyOf(expected);
    given = List.copyOf(given);
    steps = List.copyOf(steps);
  }
}
