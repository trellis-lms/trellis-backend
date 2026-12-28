package io.trellis.learningcontent.application.video.support;

import io.trellis.assessment.api.MistakeLog;
import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.VideoAnswer;
import io.trellis.learningcontent.api.dto.PracticeContext;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.application.review.support.SentenceCards;
import io.trellis.learningcontent.application.video.port.PracticeAnswerRepository;
import io.trellis.learningcontent.application.video.port.VideoTranscriptRepository;
import io.trellis.learningcontent.application.video.usecase.practicing.RecordPracticeAnswerCommand;
import io.trellis.learningcontent.domain.review.model.CardSentence;
import io.trellis.learningcontent.domain.review.policy.SentenceCardRule;
import io.trellis.learningcontent.domain.review.policy.SentenceKeys;
import io.trellis.learningcontent.domain.video.model.PracticeAnswer;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.policy.PracticeOutcomes;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;
import java.time.LocalDate;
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
   * @param card null when no card was called for
   */
  public record Logged(PracticeAnswer answer, SentenceCards.Saved card) {
    public boolean cardCreated() {
      return card != null && card.created();
    }
  }

  /** Empty when this client answer id is already stored; then nothing else happens either. */
  public Optional<Logged> append(
      final VideoLearner learner,
      final RecordPracticeAnswerCommand command,
      final Long transcriptId,
      final String clientAnswerId,
      final Instant now) {
    final LocalDate studyDate = learner.studyDayAt(now);
    final PracticeOutcome outcome =
        PracticeOutcomes.of(command.kind(), command.score(), command.selfRating());

    final Optional<PracticeAnswer> saved =
        answerRepository.append(
            new PracticeAnswer(
                null,
                learner.id(),
                new YoutubeVideoId(command.videoId()),
                transcriptId,
                new LanguageCode(command.language()),
                command.kind(),
                command.segmentStartMs(),
                command.segmentEndMs(),
                command.sentence(),
                command.answers(),
                command.correctCount(),
                command.totalCount(),
                command.score(),
                now,
                studyDate,
                outcome,
                command.selfRating(),
                command.context(),
                SentenceKeys.of(command.sentence()),
                clientAnswerId));

    return saved.map(
        answer -> {
          noteMistake(learner, answer, command);
          return new Logged(answer, sentenceCardIfDue(learner, answer, command, now));
        });
  }

  /** A shaky answer neither counts against the sentence nor clears it. */
  private void noteMistake(
      final VideoLearner learner,
      final PracticeAnswer answer,
      final RecordPracticeAnswerCommand command) {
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
            command.videoId(),
            ownTitleOf(answer, command),
            command.language(),
            answer.transcriptId(),
            command.segmentStartMs(),
            command.segmentEndMs(),
            command.sentence(),
            SentenceKeys.of(command.sentence()),
            command.translation(),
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
  private String ownTitleOf(
      final PracticeAnswer answer, final RecordPracticeAnswerCommand command) {
    final boolean lessonNamed =
        answer.context() == PracticeContext.LESSON || answer.context() == PracticeContext.REVIEW;

    return videos.titleOf(answer.videoId()).orElse(lessonNamed ? null : command.videoTitle());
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
      final RecordPracticeAnswerCommand command,
      final Instant now) {
    if (!learner.sentenceCardsAutomatic()) {
      return null;
    }
    final List<PracticeOutcome> newest =
        answerRepository.newestOutcomes(
            learner.id(),
            command.videoId(),
            SentenceKeys.of(command.sentence()),
            SentenceCardRule.ANSWERS_READ);
    if (!SentenceCardRule.needsCard(newest)) {
      return null;
    }
    return sentenceCards.saveIfAbsent(
        learner.id(),
        new LanguageCode(command.language()),
        command.sentence(),
        command.translation(),
        new CardSentence(
            new YoutubeVideoId(command.videoId()),
            answer.transcriptId(),
            command.segmentStartMs(),
            command.segmentEndMs(),
            ownTitleOf(answer, command),
            true,
            null),
        now);
  }
}
