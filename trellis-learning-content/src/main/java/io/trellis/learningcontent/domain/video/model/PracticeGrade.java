package io.trellis.learningcontent.domain.video.model;

import io.trellis.learningcontent.domain.answer.model.DictationResult;
import java.util.List;

/**
 * How the server graded one exercise.
 *
 * @param score 0..100
 * @param dictation the words of the line and how each went; null for other kinds
 * @param blanks the marked blanks of a fill-in; empty for other kinds
 */
public record PracticeGrade(
    int score,
    int correctCount,
    int totalCount,
    DictationResult dictation,
    List<PracticeBlank> blanks) {
  public PracticeGrade {
    blanks = List.copyOf(blanks);
  }
}
