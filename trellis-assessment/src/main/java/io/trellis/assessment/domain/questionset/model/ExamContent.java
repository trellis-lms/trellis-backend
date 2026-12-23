package io.trellis.assessment.domain.questionset.model;

import java.util.List;

/** A whole exam as its author saves it. */
public record ExamContent(
    String title,
    String description,
    String subject,
    String essayRubricLabel,
    List<ExamSection> sections) {
  public ExamContent {
    title = title == null ? "" : title.strip();
    description = blankToNull(description);
    subject = blankToNull(subject);
    essayRubricLabel = blankToNull(essayRubricLabel);
    sections = sections == null ? List.of() : List.copyOf(sections);
  }

  private static String blankToNull(final String text) {
    return text == null || text.isBlank() ? null : text.strip();
  }
}
