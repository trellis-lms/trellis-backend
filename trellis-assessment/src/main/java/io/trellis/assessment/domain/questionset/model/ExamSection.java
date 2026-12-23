package io.trellis.assessment.domain.questionset.model;

import java.util.List;

public record ExamSection(String title, List<ExamItem> items) {
  public ExamSection {
    title = title == null ? "" : title.strip();
    items = items == null ? List.of() : List.copyOf(items);
  }
}
