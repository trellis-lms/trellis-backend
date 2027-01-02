package io.trellis.learningcontent.application.video.support;

import io.trellis.assessment.api.MistakeLog;
import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.VideoAnswer;
import io.trellis.learningcontent.api.dto.PracticeContext;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.application.review.support.SentenceCards;
import io.trellis.learningcontent.application.video.port.PracticeAnswerRepository;
import io.trellis.learningcontent.application.video.port.VideoTranscriptRepository;
import io.trellis.learningcontent.domain.review.model.CardSentence;
import io.trellis.learningcontent.domain.review.policy.SentenceCardRule;
import io.trellis.learningcontent.domain.review.policy.SentenceKeys;
import io.trellis.learningcontent.domain.video.model.PracticeAnswer;
import io.trellis.learningcontent.domain.video.model.PracticeGrade;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.policy.PracticeGrading;
import io.trellis.learningcontent.domain.video.policy.PracticeOutcomes;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Appends a checked answer to the learner's practice history, the one log behind the streak and the
 * sentence cards, wherever the exercise was done. A miss, or two shaky answers of a sentence in a
 * row, also makes that sentence's review card when the learner lets practice do so. Runs inside the
 * caller's transaction.
 */
@Component
@RequiredArgsConstructor
public class PracticeAnswerLog {
  private final PracticeAnswerRepository answerRepository;
  private final SentenceCards sentenceCards;
  private final MistakeLog mistakes;
  private final VideoTranscriptRepository videos;

  /**
   * @param grade how the server graded the answer
   * @param card null when no card was called for
   */
  public record Logged(PracticeAnswer answer, PracticeGrade grade, SentenceCards.Saved card) {
    public boolean cardCreated() {
      return card != null && card.created();
    }
  }

  /**
   * Grades the attempt against the sentence the server holds and appends it. Empty when this client
   * answer id is already stored; then nothing else happens either.
   */
  public Optional<Logged> append(
      final VideoLearner learner,
      final PracticeAttempt attempt,
      final String clientAnswerId,
      final Instant now) {
    final PracticeSentence sentence = attempt.sentence();
    final PracticeGrade grade = gradeOf(attempt);
    final PracticeOutcome outcome =
        PracticeOutcomes.of(attempt.kind(), grade.score(), attempt.selfRating());

    final Optional<PracticeAnswer> saved =
        answerRepository.append(
            new PracticeAnswer(
                null,
                learner.id(),
                new YoutubeVideoId(sentence.videoId()),
                sentence.transcriptId(),
                new LanguageCode(sentence.language()),
                attempt.kind(),
                sentence.startMs(),
                sentence.endMs(),
                sentence.text(),
                grade.correctCount(),
                grade.totalCount(),
                grade.score(),
                now,
                learner.studyDayAt(now),
                outcome,
                attempt.selfRating(),
                attempt.context(),
                SentenceKeys.of(sentence.text()),
                clientAnswerId,
                attempt.kind() == PracticeExerciseKind.DICTATION ? attempt.typed() : null,
                PracticeGrading.GRADER_VERSION,
                sentence.reviewCardId(),
                grade.blanks()));

    return saved.map(
        answer -> {
          noteMistake(learner, answer, attempt);
          return new Logged(answer, grade, sentenceCardIfDue(learner, answer, attempt, now));
        });
  }

  /**
   * Only a sentence the server holds is graded; a typed kind on any other is refused before it gets
   * here, and a self-rated kind is graded by its rating alone.
   */
  private static PracticeGrade gradeOf(final PracticeAttempt attempt) {
    final PracticeSentence sentence = attempt.sentence();
    return switch (attempt.kind()) {
      case DICTATION ->
          PracticeGrading.dictation(
              attempt.typed(), sentence.text(), sentence.language(), sentence.pieces());
      case FILL_BLANK ->
          PracticeGrading.fillBlank(
              attempt.blanks(), sentence.text(), sentence.language(), sentence.pieces());
      case SHADOWING, LISTEN_REPEAT -> PracticeGrading.selfRated(attempt.selfRating());
    };
  }

  /** A shaky answer neither counts against the sentence nor clears it. */
  private void noteMistake(
      final VideoLearner learner, final PracticeAnswer answer, final PracticeAttempt attempt) {
    if (answer.outcome() == PracticeOutcome.SHAKY) {
      return;
    }
    final boolean typed =
        answer.kind() == PracticeExerciseKind.DICTATION
            || answer.kind() == PracticeExerciseKind.FILL_BLANK;
    mistakes.record(
        new VideoAnswer(
            learner.userId(),
            answer.id(),
            answer.videoId().value(),
            ownTitleOf(answer, attempt),
            answer.language().value(),
            answer.transcriptId(),
            answer.segmentStartMs(),
            answer.segmentEndMs(),
            answer.sentence(),
            answer.sentenceKey(),
            attempt.translation(),
            mistakeKindOf(answer.kind()),
            answer.outcome() == PracticeOutcome.FINE,
            typed ? String.join(" ", answer.answers()) : null,
            answer.answeredAt()));
  }

  /**
   * The notebook and the sentence card name a video by its own title. A lesson and the cards it
   * leaves report the lesson's title, which one video can have several of, so only self-study's
   * report stands in.
   */
  private String ownTitleOf(final PracticeAnswer answer, final PracticeAttempt attempt) {
    final boolean lessonNamed =
        answer.context() == PracticeContext.LESSON || answer.context() == PracticeContext.REVIEW;

    return videos.titleOf(answer.videoId()).orElse(lessonNamed ? null : attempt.videoTitle());
  }

  private static MistakeKind mistakeKindOf(final PracticeExerciseKind kind) {
    return switch (kind) {
      case FILL_BLANK -> MistakeKind.VIDEO_FILL_BLANK;
      case DICTATION -> MistakeKind.DICTATION;
      case SHADOWING -> MistakeKind.SHADOWING;
      case LISTEN_REPEAT -> MistakeKind.LISTEN_REPEAT;
    };
  }

  /** Read after the append, so the answer just stored is the newest. */
  private SentenceCards.Saved sentenceCardIfDue(
      final VideoLearner learner,
      final PracticeAnswer answer,
      final PracticeAttempt attempt,
      final Instant now) {
    if (!learner.sentenceCardsAutomatic()) {
      return null;
    }
    final List<PracticeOutcome> newest =
        answerRepository.newestOutcomes(
            learner.id(),
            answer.videoId().value(),
            answer.sentenceKey(),
            SentenceCardRule.ANSWERS_READ);
    if (!SentenceCardRule.needsCard(newest)) {
      return null;
    }
    return sentenceCards.saveIfAbsent(
        learner.id(),
        answer.language(),
        answer.sentence(),
        attempt.translation(),
        new CardSentence(
            answer.videoId(),
            answer.transcriptId(),
            answer.segmentStartMs(),
            answer.segmentEndMs(),
            ownTitleOf(answer, attempt),
            true,
            null),
        now);
  }
}
