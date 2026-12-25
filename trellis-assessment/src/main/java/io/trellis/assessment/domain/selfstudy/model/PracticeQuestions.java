package io.trellis.assessment.domain.selfstudy.model;

import java.util.List;

/** The questions of a set in the order of its text, and the number the next new one takes. */
public record PracticeQuestions(List<PracticeQuestion> items, int nextNumber) {
  public PracticeQuestions {
    items = List.copyOf(items);
  }
}
