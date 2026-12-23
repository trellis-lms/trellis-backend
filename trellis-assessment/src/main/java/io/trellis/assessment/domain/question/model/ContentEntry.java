package io.trellis.assessment.domain.question.model;

/** One option, statement or item a learner sees, with an id the answer key refers to. */
public record ContentEntry(String id, String text) {
  public ContentEntry {
    text = text == null ? "" : text.strip();
  }
}
