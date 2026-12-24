package io.trellis.learningcontent.application.review.usecase.saving;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.CardSourceRepository;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.application.review.support.ReviewCardViews;
import io.trellis.learningcontent.application.review.support.TranscriptRefs;
import io.trellis.learningcontent.application.review.view.SavedReviewCardView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.CardSchedule;
import io.trellis.learningcontent.domain.review.model.CardSource;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.TopicChoice;
import io.trellis.learningcontent.domain.review.policy.Lemmas;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saves a word as a card of the learner's own deck. One card per base form ("passions" joins
 * "passion"): a save of a word the learner has adds the sentence to that card, once, and a card
 * with no meaning yet takes the new one. A first save of a word made at once on two devices lands
 * once.
 */
@Service
@RequiredArgsConstructor
public class SaveWordUseCase {
  private final VideoLearners learners;
  private final ReviewCardRepository cards;
  private final CardSourceRepository sources;
  private final TranscriptRefs transcripts;
  private final ReviewCardViews views;
  private final ValidationPipeline<SaveWordCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "review.word.save")
  public SavedReviewCardView execute(final RequestContext ctx, final SaveWordCommand command) {
    validationPipeline.validate(ctx, command);
    final SaveWordCommand.SentenceSource source = command.source();
    final Long transcriptId = transcripts.idOf(source.transcriptId(), source.videoId());
    final VideoLearner learner = learners.resolve(ctx);
    final Instant now = DatabaseInstants.now(clock);
    final String lemma = Lemmas.of(command.surface(), command.language());

    final Optional<ReviewCard> existing = cards.lockWord(learner.id(), command.language(), lemma);
    final boolean created;
    ReviewCard card;
    if (existing.isPresent()) {
      created = false;
      card = existing.get();
    } else {
      final Optional<ReviewCard> inserted =
          cards.insertIfAbsent(draft(learner, command, lemma, now));
      created = inserted.isPresent();
      card =
          inserted.orElseGet(
              () ->
                  cards
                      .lockWord(learner.id(), command.language(), lemma)
                      .orElseThrow(
                          () ->
                              new IllegalStateException(
                                  LearningContentMessages.REVIEW_CARD_VANISHED_AFTER_INSERT)));
    }

    sources.addIfAbsent(
        new CardSource(
            null,
            card.id(),
            learner.id(),
            source.sentence().strip(),
            new YoutubeVideoId(source.videoId()),
            transcriptId,
            source.startMs(),
            source.endMs(),
            now));
    if (!created) {
      final ReviewCard withMeaning = card.withMeaningIfEmpty(command.meaning(), now);
      if (withMeaning != card) {
        cards.update(withMeaning);
        card = withMeaning;
      }
    }
    return new SavedReviewCardView(views.of(card), created);
  }

  private static ReviewCard draft(
      final VideoLearner learner,
      final SaveWordCommand command,
      final String lemma,
      final Instant now) {
    return new ReviewCard(
        null,
        learner.id(),
        CardType.WORD,
        new LanguageCode(command.language()),
        lemma,
        command.surface().strip(),
        command.meaning() == null ? "" : command.meaning().strip(),
        "",
        command.partOfSpeech(),
        command.pronunciation(),
        null,
        TopicChoice.AUTOMATIC,
        DeckKind.OWN,
        null,
        CardSchedule.fresh(now),
        null,
        null,
        now,
        now,
        0);
  }
}
