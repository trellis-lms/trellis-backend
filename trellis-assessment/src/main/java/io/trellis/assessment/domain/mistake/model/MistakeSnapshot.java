package io.trellis.assessment.domain.mistake.model;

import java.util.List;

/**
 * The item as it was when answered, kept for sources without immutable revisions. Exactly one part
 * is set; an exam question is read from its revision and has neither.
 */
public record MistakeSnapshot(Question question, Sentence sentence) {

  public record Question(
      String prompt, List<Option> options, List<String> accepted, String explanation) {}

  public record Option(String id, String text, boolean correct) {}

  public record Sentence(
      String text,
      String translation,
      String videoId,
      String videoTitle,
      String language,
      String transcriptId,
      long startMs,
      long endMs) {}
}
