package io.trellis.learningcontent.domain.video.model;

import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.dto.PracticeContext;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.dto.SelfRating;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * One answered practice exercise. Write-once history: it is never updated, so it carries no
 * version.
 *
 * @param id null before it is saved
 * @param learnerId the {@code video_learner} that answered
 * @param studyDate the answer's 04:00 study day in the learner's time zone, fixed at write time so
 *     a later time-zone change does not move history
 * @param transcriptId null for a transcript that lives only in the browser (listening mode)
 * @param score 0..100
 * @param outcome decided by the server from the score or the self-rating
 * @param selfRating set for the self-rated kinds only
 * @param sentenceKey the normalized sentence, the key of its sentence card
 * @param clientAnswerId the browser's id of a lesson answer, so a resend counts once; else null
 * @param typedText a dictation as typed; null for other kinds
 * @param graderVersion the comparer rules that graded the answer
 * @param reviewCardId the review card a review exercise was done for, else null
 * @param blanks the marked blanks of a fill-in answer; empty for other kinds
 */
public record PracticeAnswer(
    Long id,
    long learnerId,
    YoutubeVideoId videoId,
    Long transcriptId,
    LanguageCode language,
    PracticeExerciseKind kind,
    long segmentStartMs,
    long segmentEndMs,
    String sentence,
    int correctCount,
    int totalCount,
    int score,
    Instant answeredAt,
    LocalDate studyDate,
    PracticeOutcome outcome,
    SelfRating selfRating,
    PracticeContext context,
    String sentenceKey,
    String clientAnswerId,
    String typedText,
    String graderVersion,
    Long reviewCardId,
    List<PracticeBlank> blanks) {

  public PracticeAnswer {
    Checks.notNull(videoId, LearningContentMessages.Fields.VIDEO_ID);
    Checks.notNull(language, LearningContentMessages.Fields.LANGUAGE);
    Checks.notNull(kind, LearningContentMessages.Fields.KIND);
    Checks.notNull(sentence, LearningContentMessages.Fields.SENTENCE);
    Checks.notNull(answeredAt, LearningContentMessages.Fields.ANSWERED_AT);
    Checks.notNull(studyDate, LearningContentMessages.Fields.STUDY_DATE);
    Checks.notNull(outcome, LearningContentMessages.Fields.OUTCOME);
    Checks.notNull(context, LearningContentMessages.Fields.CONTEXT);
    Checks.notNull(sentenceKey, LearningContentMessages.Fields.SENTENCE_KEY);
    blanks = blanks == null ? List.of() : List.copyOf(blanks);
  }

  /** What the learner gave: the typed sentence, the typed words, or the self-rating. */
  public List<String> answers() {
    return given(kind, typedText, blanks.stream().map(PracticeBlank::typed).toList(), selfRating);
  }

  /** The same list from the stored parts of an answer. */
  public static List<String> given(
      final PracticeExerciseKind kind,
      final String typedText,
      final List<String> typedBlanks,
      final SelfRating selfRating) {
    return switch (kind) {
      case DICTATION -> typedText == null ? List.of() : List.of(typedText);
      case FILL_BLANK -> List.copyOf(typedBlanks);
      case SHADOWING, LISTEN_REPEAT ->
          selfRating == null ? List.of() : List.of(selfRating.name().toLowerCase(Locale.ROOT));
    };
  }

  /** The same answer as stored under {@code storedId}. */
  public PracticeAnswer withId(final long storedId) {
    return new PracticeAnswer(
        storedId,
        learnerId,
        videoId,
        transcriptId,
        language,
        kind,
        segmentStartMs,
        segmentEndMs,
        sentence,
        correctCount,
        totalCount,
        score,
        answeredAt,
        studyDate,
        outcome,
        selfRating,
        context,
        sentenceKey,
        clientAnswerId,
        typedText,
        graderVersion,
        reviewCardId,
        blanks);
  }
}
