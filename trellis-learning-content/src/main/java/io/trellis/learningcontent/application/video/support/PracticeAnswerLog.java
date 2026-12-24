package io.trellis.learningcontent.application.video.support;

import io.trellis.learningcontent.application.review.support.SentenceCards;
import io.trellis.learningcontent.application.video.port.PracticeAnswerRepository;
import io.trellis.learningcontent.application.video.usecase.practicing.RecordPracticeAnswerCommand;
import io.trellis.learningcontent.domain.review.model.CardSentence;
import io.trellis.learningcontent.domain.review.policy.SentenceCardRule;
import io.trellis.learningcontent.domain.review.policy.SentenceKeys;
import io.trellis.learningcontent.domain.video.model.PracticeAnswer;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.policy.PracticeOutcomes;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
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
    final LocalDate studyDate = StudyDay.of(now, ZoneId.of(learner.timeZone()));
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
        answer -> new Logged(answer, sentenceCardIfDue(learner, command, transcriptId, now)));
  }

  /** Read after the append, so the answer just stored is the newest. */
  private SentenceCards.Saved sentenceCardIfDue(
      final VideoLearner learner,
      final RecordPracticeAnswerCommand command,
      final Long transcriptId,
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
            transcriptId,
            command.segmentStartMs(),
            command.segmentEndMs(),
            command.videoTitle(),
            true,
            null),
        now);
  }
}
