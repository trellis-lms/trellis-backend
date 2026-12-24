package io.trellis.learningcontent.application.video.usecase.practicing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.support.SentenceCards;
import io.trellis.learningcontent.application.video.mapper.PracticeAnswerMapper;
import io.trellis.learningcontent.application.video.port.PracticeAnswerRepository;
import io.trellis.learningcontent.application.video.port.VideoLearnerRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.support.VideoTranscriptLoader;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.application.video.view.PracticeAnswerView;
import io.trellis.learningcontent.domain.review.model.CardSentence;
import io.trellis.learningcontent.domain.review.policy.SentenceCardRule;
import io.trellis.learningcontent.domain.review.policy.SentenceKeys;
import io.trellis.learningcontent.domain.video.model.PracticeAnswer;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.policy.PracticeOutcomes;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records one answered practice exercise, the raw material for the learner's progress, review and
 * lessons later. The learner is the signed-in user's {@link VideoLearner}; the study date is the
 * answer's calendar day in that learner's time zone. The same transaction moves the learner's
 * streak, and an {@code Idempotency-Key} makes a resend (the browser re-sends on page leave) return
 * the first result instead of a second row. A miss, or two shaky answers of a sentence in a row,
 * also makes that sentence's review card when the learner lets practice do so.
 */
@Service
@RequiredArgsConstructor
public class RecordPracticeAnswerUseCase {
  private static final String FIELD_TRANSCRIPT_ID = "transcriptId";

  private final PracticeAnswerRepository answerRepository;
  private final VideoLearners learners;
  private final VideoLearnerRepository learnerRepository;
  private final VideoTranscriptLoader transcriptLoader;
  private final ValidationPipeline<RecordPracticeAnswerCommand> validationPipeline;
  private final SentenceCards sentenceCards;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // The key is scoped to the caller: two users may well pick the same client-generated key.
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Observed(name = "video.practice.answer.record")
  public PracticeAnswerView execute(
      final RequestContext ctx,
      final RecordPracticeAnswerCommand command,
      final String idempotencyKey) {
    validationPipeline.validate(ctx, command);

    final VideoLearner learner = learners.resolve(ctx);
    final Instant now = DatabaseInstants.now(clock);
    final LocalDate studyDate = LocalDate.ofInstant(now, ZoneId.of(learner.timeZone()));
    final Long transcriptId = transcriptIdOf(command);
    final String sentenceKey = SentenceKeys.of(command.sentence());
    final PracticeOutcome outcome =
        PracticeOutcomes.of(command.kind(), command.score(), command.selfRating());

    final PracticeAnswer saved =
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
                sentenceKey));
    // One guarded statement: a second answer of the same day matches no row and changes nothing.
    learnerRepository.recordStudyDay(learner.id(), studyDate, now);

    final SentenceCards.Saved card = sentenceCardIfDue(learner, command, transcriptId, now);
    return card == null
        ? PracticeAnswerMapper.toPracticeAnswerView(saved, null, false)
        : PracticeAnswerMapper.toPracticeAnswerView(saved, card.card(), card.created());
  }

  /**
   * A miss, or two shaky answers in a row, puts the sentence into review: once, whatever the number
   * of misses. Read after the append, so the answer just stored is the newest.
   */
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
            true),
        now);
  }

  /**
   * A transcript id must name a real transcript of the answered video; listening-mode answers come
   * without one.
   */
  private Long transcriptIdOf(final RecordPracticeAnswerCommand command) {
    if (command.transcriptId() == null) {
      return null;
    }
    final VideoTranscript transcript = transcriptLoader.load(command.transcriptId());
    final Violations violations = new Violations();
    violations.check(
        transcript.videoId().value().equals(command.videoId()),
        FIELD_TRANSCRIPT_ID,
        VideoValidationCodes.MISMATCH,
        "transcriptId does not belong to the video");
    violations.throwIfAny();
    return transcript.id();
  }
}
