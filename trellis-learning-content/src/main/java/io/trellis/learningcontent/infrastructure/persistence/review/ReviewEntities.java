package io.trellis.learningcontent.infrastructure.persistence.review;

import io.trellis.learningcontent.domain.review.model.CardSchedule;
import io.trellis.learningcontent.domain.review.model.CardSentence;
import io.trellis.learningcontent.domain.review.model.CardSource;
import io.trellis.learningcontent.domain.review.model.CardState;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.review.model.LessonDeck;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.ReviewLog;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Instant;
import java.util.List;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** The one place that converts between the review aggregates and their rows (ADR 0004). */
final class ReviewEntities {
  private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {};
  private static final TypeReference<List<WordTopic>> TOPICS = new TypeReference<>() {};
  private static final TypeReference<List<ReadingPiece>> PIECES = new TypeReference<>() {};

  private ReviewEntities() {}

  static List<String> strings(final String stored, final JsonMapper json) {
    return json.readValue(stored, STRINGS);
  }

  static ReviewCard toDomain(final ReviewCardEntity row, final JsonMapper json) {
    return new ReviewCard(
        row.getId(),
        row.getLearnerId(),
        row.getCardType(),
        new LanguageCode(row.getLanguage()),
        row.getCardKey(),
        row.getSurface(),
        row.getMeaning(),
        row.getNote(),
        row.getPartOfSpeech(),
        row.getCardType() == CardType.WORD ? json.readValue(row.getPronunciation(), STRINGS) : null,
        row.getTopic(),
        row.getTopicChoice(),
        json.readValue(row.getTopicSuggestions(), TOPICS),
        row.getDeckKind(),
        row.getDeckKind() == DeckKind.LESSON
            ? new LessonDeck(row.getLessonId(), row.getLessonTitle())
            : null,
        row.getCardType() == CardType.SENTENCE ? sentenceOf(row, json) : null,
        new CardSchedule(
            row.getState(),
            row.getDueAt(),
            row.getStability(),
            row.getDifficulty(),
            row.getReps(),
            row.getLapses(),
            row.getLearningStep(),
            row.getScheduledDays(),
            row.getLastReviewedAt()),
        row.getSuspendedAt(),
        row.getBuriedUntil(),
        row.getCreatedAt(),
        row.getUpdatedAt(),
        row.getVersion());
  }

  static CardSource toDomain(final ReviewCardSourceEntity row) {
    return new CardSource(
        row.getId(),
        row.getCardId(),
        row.getLearnerId(),
        row.getSentence(),
        new YoutubeVideoId(row.getYoutubeVideoId()),
        row.getTranscriptId(),
        row.getSegmentStartMs(),
        row.getSegmentEndMs(),
        row.getCreatedAt());
  }

  static ReviewLog toDomain(final ReviewLogEntity row, final JsonMapper json) {
    return new ReviewLog(
        row.getId(),
        row.getLearnerId(),
        row.getCardId(),
        row.getClientReviewId(),
        row.getCardType(),
        row.getWord(),
        row.getRating(),
        row.getStateBefore(),
        row.getStateAfter(),
        row.getReviewedAt(),
        row.getStudyDate(),
        row.getElapsedDays(),
        row.getScheduledDays(),
        row.getDueAfter(),
        row.getDurationMs(),
        row.getAlgorithmVersion(),
        scheduleOf(json.readValue(row.getScheduleBefore(), ScheduleJson.class)),
        row.getVersionAfter(),
        row.getUndoneAt());
  }

  static String scheduleJson(final CardSchedule schedule, final JsonMapper json) {
    return json.writeValueAsString(
        new ScheduleJson(
            schedule.state(),
            schedule.dueAt().toString(),
            schedule.stability(),
            schedule.difficulty(),
            schedule.reps(),
            schedule.lapses(),
            schedule.learningStep(),
            schedule.scheduledDays(),
            schedule.lastReviewedAt() == null ? null : schedule.lastReviewedAt().toString()));
  }

  private static CardSchedule scheduleOf(final ScheduleJson stored) {
    return new CardSchedule(
        stored.state(),
        Instant.parse(stored.dueAt()),
        stored.stability(),
        stored.difficulty(),
        stored.reps(),
        stored.lapses(),
        stored.learningStep(),
        stored.scheduledDays(),
        stored.lastReviewedAt() == null ? null : Instant.parse(stored.lastReviewedAt()));
  }

  private static CardSentence sentenceOf(final ReviewCardEntity row, final JsonMapper json) {
    return new CardSentence(
        new YoutubeVideoId(row.getYoutubeVideoId()),
        row.getTranscriptId(),
        row.getSegmentStartMs(),
        row.getSegmentEndMs(),
        row.getVideoTitle(),
        Boolean.TRUE.equals(row.getSpokenInVideo()),
        json.readValue(row.getPronunciation(), PIECES));
  }

  /** The shape of {@code review_log.schedule_before}. */
  record ScheduleJson(
      CardState state,
      String dueAt,
      double stability,
      double difficulty,
      int reps,
      int lapses,
      int learningStep,
      int scheduledDays,
      String lastReviewedAt) {}
}
