package io.trellis.learningcontent.application.review.usecase.saving;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.support.ReviewCardViews;
import io.trellis.learningcontent.application.review.support.SentenceCards;
import io.trellis.learningcontent.application.review.support.TranscriptRefs;
import io.trellis.learningcontent.application.review.view.SavedReviewCardView;
import io.trellis.learningcontent.application.video.port.VideoTranscriptRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.CardSentence;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saves a sentence of a video as a card of that video's deck: one card per video and normalized
 * sentence. A save always makes the card, even when the learner turned automatic sentence cards
 * off.
 */
@Service
@RequiredArgsConstructor
public class SaveSentenceUseCase {
  private final VideoLearners learners;
  private final SentenceCards sentenceCards;
  private final TranscriptRefs transcripts;
  private final VideoTranscriptRepository videos;
  private final ReviewCardViews views;
  private final ValidationPipeline<SaveSentenceCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "review.sentence.save")
  public SavedReviewCardView execute(final RequestContext ctx, final SaveSentenceCommand command) {
    validationPipeline.validate(ctx, command);
    final Long transcriptId = transcripts.idOf(command.transcriptId(), command.videoId());
    final VideoLearner learner = learners.resolve(ctx);
    final YoutubeVideoId videoId = new YoutubeVideoId(command.videoId());
    final SentenceCards.Saved saved =
        sentenceCards.saveIfAbsent(
            learner.id(),
            new LanguageCode(command.language()),
            command.sentence(),
            command.translation(),
            new CardSentence(
                videoId,
                transcriptId,
                command.startMs(),
                command.endMs(),
                videos.titleOf(videoId).orElse(command.videoTitle()),
                !Boolean.FALSE.equals(command.spokenInVideo()),
                null),
            DatabaseInstants.now(clock));
    return new SavedReviewCardView(views.of(saved.card()), saved.created());
  }
}
