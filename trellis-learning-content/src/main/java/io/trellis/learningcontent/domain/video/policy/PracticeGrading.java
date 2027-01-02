package io.trellis.learningcontent.domain.video.policy;

import io.trellis.learningcontent.api.dto.SelfRating;
import io.trellis.learningcontent.domain.answer.model.DictationResult;
import io.trellis.learningcontent.domain.answer.policy.AnswerAlignment;
import io.trellis.learningcontent.domain.answer.policy.DictationMarking;
import io.trellis.learningcontent.domain.answer.policy.ReadingPieces;
import io.trellis.learningcontent.domain.video.model.PracticeBlank;
import io.trellis.learningcontent.domain.video.model.PracticeGrade;
import io.trellis.learningcontent.domain.video.model.TypedBlank;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import java.util.ArrayList;
import java.util.List;

/**
 * Grades an exercise against the line the server holds. The comparison rules are the answer
 * comparer's; this only turns its result into the exercise's score.
 */
public final class PracticeGrading {
  /** Which rules graded an answer; a change of the comparer gets a new one. */
  public static final String GRADER_VERSION = "answer-text/1";

  public static final int FULL_SCORE = 100;

  /** A self-rating as a score, so it sits on the same 0..100 scale as the typed exercises. */
  private static final int HARD_SCORE = 30;

  private static final int OK_SCORE = 70;

  private PracticeGrading() {}

  public static PracticeGrade dictation(
      final String typed,
      final String line,
      final String language,
      final List<ReadingPiece> pieces) {
    final DictationResult result = DictationMarking.compare(typed, line, language, pieces);
    final int score = result.accuracy();
    return new PracticeGrade(score, score == FULL_SCORE ? 1 : 0, 1, result, List.of());
  }

  /** Each blank is graded alone; the score is the share of blanks right. */
  public static PracticeGrade fillBlank(
      final List<TypedBlank> typed,
      final String line,
      final String language,
      final List<ReadingPiece> pieces) {
    final List<PracticeBlank> blanks = new ArrayList<>(typed.size());
    int correct = 0;
    for (int position = 0; position < typed.size(); position++) {
      final TypedBlank blank = typed.get(position);
      final String expected = line.substring(blank.start(), blank.end());
      final boolean right =
          AnswerAlignment.isSameAnswer(
              blank.typed(),
              expected,
              language,
              ReadingPieces.between(line, pieces, blank.start(), blank.end()));
      if (right) {
        correct++;
      }
      blanks.add(
          new PracticeBlank(
              position,
              blank.start(),
              blank.end(),
              expected,
              blank.typed(),
              right,
              !right && AnswerAlignment.isAccentSlip(blank.typed(), expected, language)));
    }
    final int total = blanks.size();
    final int score =
        total == 0 ? 0 : (int) Math.floor((double) correct / total * FULL_SCORE + 0.5);
    return new PracticeGrade(score, correct, total, null, blanks);
  }

  public static PracticeGrade selfRated(final SelfRating rating) {
    final int score =
        switch (rating) {
          case HARD -> HARD_SCORE;
          case OK -> OK_SCORE;
          case GOOD -> FULL_SCORE;
        };
    return new PracticeGrade(score, rating == SelfRating.HARD ? 0 : 1, 1, null, List.of());
  }
}
