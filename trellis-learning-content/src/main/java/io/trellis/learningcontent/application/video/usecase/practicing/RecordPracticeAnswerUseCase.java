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
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.PracticeAnswerLog;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.support.VideoTranscriptLoader;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.application.video.view.PracticeAnswerView;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records one answered practice exercise, the raw material for the learner's progress, review and
 * lessons later. The learner is the signed-in user's {@link VideoLearner}; the study date is the
 * answer's {@link StudyDay} in that learner's time zone, which is all the streak needs: it is read
 * from the answers, never counted here. An {@code Idempotency-Key} makes a resend (the browser
 * re-sends on page leave) return the first result instead of a second row. A miss, or two shaky
 * answers of a sentence in a row, also makes that sentence's review card when the learner lets
 * practice do so.
 */
@Service
@RequiredArgsConstructor
public class RecordPracticeAnswerUseCase {
  private static final String FIELD_TRANSCRIPT_ID = "transcriptId";

  private final PracticeAnswerLog answerLog;
  private final VideoLearners learners;
  private final VideoTranscriptLoader transcriptLoader;
  private final ValidationPipeline<RecordPracticeAnswerCommand> validationPipeline;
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
    // Without a client answer id the append cannot be refused.
    final PracticeAnswerLog.Logged logged =
        answerLog
            .append(learner, command, transcriptIdOf(command), null, DatabaseInstants.now(clock))
            .orElseThrow();

    final SentenceCards.Saved card = logged.card();
    return card == null
        ? PracticeAnswerMapper.toPracticeAnswerView(logged.answer(), null, false)
        : PracticeAnswerMapper.toPracticeAnswerView(logged.answer(), card.card(), card.created());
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
