package io.trellis.learningcontent.application.review.mapper;

import io.trellis.learningcontent.application.review.view.CardSentenceView;
import io.trellis.learningcontent.application.review.view.CardSourceView;
import io.trellis.learningcontent.application.review.view.DeckRefView;
import io.trellis.learningcontent.application.review.view.RatingPreviewView;
import io.trellis.learningcontent.application.review.view.ReviewCardStateView;
import io.trellis.learningcontent.application.review.view.ReviewCardView;
import io.trellis.learningcontent.application.video.mapper.TranscriptReadingMapper;
import io.trellis.learningcontent.domain.review.fsrs.FsrsScheduler;
import io.trellis.learningcontent.domain.review.model.CardSchedule;
import io.trellis.learningcontent.domain.review.model.CardSentence;
import io.trellis.learningcontent.domain.review.model.CardSource;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.review.model.LessonDeck;
import io.trellis.learningcontent.domain.review.model.Rating;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.policy.SentencePronunciation;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Hand-written mapping of review cards to their views. */
public final class ReviewCardMapper {
  /** The deck id of the learner's own words. */
  public static final String OWN_DECK_ID = "own";

  /** A video deck's id is this prefix and the YouTube video id. */
  public static final String VIDEO_DECK_PREFIX = "video-";

  /** A lesson deck's id is this prefix and the lesson id. */
  public static final String LESSON_DECK_PREFIX = "lesson-";

  private ReviewCardMapper() {}

  /**
   * @param key the video id of a video deck, the lesson id of a lesson deck, ignored for the own
   *     deck
   */
  public static String deckIdOf(final DeckKind kind, final String key) {
    return switch (kind) {
      case OWN -> OWN_DECK_ID;
      case VIDEO -> VIDEO_DECK_PREFIX + key;
      case LESSON -> LESSON_DECK_PREFIX + key;
    };
  }

  /** A card without previews, as the list and the detail read it. */
  public static ReviewCardView toView(final ReviewCard card, final List<CardSource> sources) {
    return view(card, sources, List.of());
  }

  /** A card with the four ratings' outcomes computed at {@code now}, as the queue reads it. */
  public static ReviewCardView toQueueView(final ReviewCard card, final Instant now) {
    return view(card, List.of(), previewsOf(card.schedule(), now));
  }

  private static ReviewCardView view(
      final ReviewCard card,
      final List<CardSource> sources,
      final List<RatingPreviewView> previews) {
    final CardSchedule schedule = card.schedule();
    final CardSentence sentence = card.sentence();
    return new ReviewCardView(
        String.valueOf(card.id()),
        card.version(),
        card.cardType(),
        card.surface(),
        card.cardKey(),
        card.meaning(),
        card.note(),
        card.partOfSpeech(),
        pronunciationOf(card),
        card.language().value(),
        card.topic(),
        card.topicChoice(),
        card.topicSuggestions(),
        deckOf(card),
        sentence == null ? null : sentenceView(sentence),
        sources.stream().map(ReviewCardMapper::sourceView).toList(),
        card.isSuspended()
            ? ReviewCardStateView.SUSPENDED
            : ReviewCardStateView.valueOf(schedule.state().name()),
        schedule.dueAt(),
        card.buriedUntil(),
        schedule.stability(),
        schedule.difficulty(),
        schedule.reps(),
        schedule.lapses(),
        schedule.learningStep(),
        schedule.scheduledDays(),
        schedule.lastReviewedAt(),
        card.createdAt(),
        previews);
  }

  private static List<String> pronunciationOf(final ReviewCard card) {
    return card.cardType() == CardType.SENTENCE
        ? SentencePronunciation.of(card.sentence().readingPieces())
        : card.pronunciation();
  }

  private static DeckRefView deckOf(final ReviewCard card) {
    final LessonDeck lesson = card.lesson();
    if (lesson != null) {
      return new DeckRefView(
          deckIdOf(DeckKind.LESSON, String.valueOf(lesson.lessonId())),
          DeckKind.LESSON,
          lesson.title());
    }
    if (card.deckKind() == DeckKind.OWN || card.sentence() == null) {
      return new DeckRefView(OWN_DECK_ID, DeckKind.OWN, null);
    }
    final CardSentence sentence = card.sentence();
    return new DeckRefView(
        deckIdOf(DeckKind.VIDEO, sentence.videoId().value()),
        DeckKind.VIDEO,
        sentence.videoTitle());
  }

  private static CardSentenceView sentenceView(final CardSentence sentence) {
    return new CardSentenceView(
        sentence.videoId().value(),
        sentence.transcriptId() == null ? null : String.valueOf(sentence.transcriptId()),
        sentence.startMs(),
        sentence.endMs(),
        sentence.videoTitle(),
        sentence.spokenInVideo(),
        sentence.readingPieces().stream()
            .map(TranscriptReadingMapper::toReadingPieceView)
            .toList());
  }

  private static CardSourceView sourceView(final CardSource source) {
    return new CardSourceView(
        String.valueOf(source.id()),
        source.sentence(),
        source.videoId().value(),
        source.transcriptId() == null ? null : String.valueOf(source.transcriptId()),
        source.startMs(),
        source.endMs(),
        source.createdAt());
  }

  private static List<RatingPreviewView> previewsOf(
      final CardSchedule schedule, final Instant now) {
    final Map<Rating, CardSchedule> outcomes = FsrsScheduler.preview(schedule, now);
    final List<RatingPreviewView> previews = new ArrayList<>(outcomes.size());
    for (final Rating rating : Rating.values()) {
      final CardSchedule next = outcomes.get(rating);
      previews.add(new RatingPreviewView(rating, next.dueAt(), next.scheduledDays()));
    }
    return previews;
  }
}
