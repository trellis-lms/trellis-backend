package io.trellis.learningcontent.infrastructure.persistence.review;

import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.review.port.CardFilter;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.domain.review.model.CardSchedule;
import io.trellis.learningcontent.domain.review.model.CardSentence;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import io.trellis.learningcontent.domain.review.policy.SearchText;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/**
 * Implements {@link ReviewCardRepository}. The three queue lists are each one statement with a
 * {@code LIMIT}, served by {@code ix_review_card_learner_due} and {@code
 * ix_review_card_learner_created}; their optional filters are spliced as fixed conditions with
 * bound values.
 */
@Repository
@RequiredArgsConstructor
class JpaReviewCardRepository implements ReviewCardRepository {
  private static final String ACTIVE_CARDS =
      """
      SELECT c.* FROM review_card c
       WHERE c.learner_id = :learnerId
         AND c.suspended_at IS NULL
         AND (c.buried_until IS NULL OR c.buried_until <= :now)
      """;
  private static final String LEARNING_DUE =
      " AND c.state IN ('LEARNING', 'RELEARNING') AND c.due_at <= :until";
  private static final String REVIEWS_DUE = " AND c.state = 'REVIEW' AND c.due_at < :before";
  private static final String NEW_OF_TYPE = " AND c.state = 'NEW' AND c.card_type = :cardType";
  private static final String BY_DUE = " ORDER BY c.due_at, c.id LIMIT :limit";
  private static final String BY_AGE = " ORDER BY c.created_at, c.id LIMIT :limit";
  private static final String DECK_KIND = " AND c.deck_kind = :deckKind";
  private static final String VIDEO = " AND c.youtube_video_id = :videoId";
  private static final String LESSON = " AND c.lesson_id = :lessonId";
  private static final String TOPIC = " AND c.topic = :topic";
  private static final String LANGUAGE = " AND c.language = :language";
  private static final String PRONUNCIATION_SEPARATOR = " ";

  @PersistenceContext private EntityManager entityManager;

  private final ReviewCardJpaRepository cards;
  private final ReviewCardSourceJpaRepository sources;
  private final JsonMapper json;

  @Override
  public Optional<ReviewCard> findOwned(final long id, final long learnerId) {
    return cards.findOwned(id, learnerId).map(this::toDomain);
  }

  @Override
  public Optional<ReviewCard> lockOwned(final long id, final long learnerId) {
    return cards.lockOwned(id, learnerId).map(this::toDomain);
  }

  @Override
  public List<ReviewCard> lockOwnedAll(final Collection<Long> ids, final long learnerId) {
    if (ids.isEmpty()) {
      return List.of();
    }
    return cards.lockOwnedAll(ids, learnerId).stream().map(this::toDomain).toList();
  }

  @Override
  public Optional<ReviewCard> lockWord(
      final long learnerId, final String language, final String lemma) {
    return cards.lockWord(learnerId, language, lemma).map(this::toDomain);
  }

  @Override
  public void fillPronunciation(final ReviewCard card) {
    cards.fillPronunciation(
        card.id(), json.writeValueAsString(card.pronunciation()), searchTextOf(card));
  }

  @Override
  public Optional<ReviewCard> lockSentence(
      final long learnerId, final String videoId, final String sentenceKey) {
    return cards.lockSentence(learnerId, videoId, sentenceKey).map(this::toDomain);
  }

  @Override
  public Optional<ReviewCard> insertIfAbsent(final ReviewCard draft) {
    final CardSchedule schedule = draft.schedule();
    final CardSentence sentence = draft.sentence();
    final List<Long> ids =
        cards.insertIfAbsent(
            draft.learnerId(),
            draft.cardType().name(),
            draft.language().value(),
            draft.cardKey(),
            draft.surface(),
            draft.meaning(),
            draft.note(),
            draft.partOfSpeech() == null ? null : draft.partOfSpeech().name(),
            json.writeValueAsString(draft.pronunciation()),
            searchTextOf(draft),
            draft.topic() == null ? null : draft.topic().name(),
            draft.topicChoice().name(),
            draft.deckKind().name(),
            sentence == null ? null : sentence.videoId().value(),
            sentence == null ? null : sentence.transcriptId(),
            sentence == null ? null : sentence.startMs(),
            sentence == null ? null : sentence.endMs(),
            sentence == null ? null : sentence.videoTitle(),
            sentence == null ? null : sentence.spokenInVideo(),
            draft.lesson() == null ? null : draft.lesson().lessonId(),
            draft.lesson() == null ? null : draft.lesson().title(),
            schedule.state().name(),
            schedule.dueAt(),
            schedule.stability(),
            schedule.difficulty(),
            schedule.reps(),
            schedule.lapses(),
            schedule.learningStep(),
            schedule.scheduledDays(),
            schedule.lastReviewedAt(),
            draft.createdAt(),
            draft.version());
    if (ids.isEmpty()) {
      return Optional.empty();
    }
    if (draft.cardType() == CardType.SENTENCE && sentence.transcriptId() != null) {
      // Held until this card commits: readings stored meanwhile then see it, and readings being
      // stored right now are waited for and copied here.
      cards.shareLockReading(sentence.transcriptId());
      cards.copyReadings(sentence.transcriptId(), ids.getFirst());
    }
    return Optional.of(
        cards
            .findOwned(ids.getFirst(), draft.learnerId())
            .map(this::toDomain)
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        LearningContentMessages.REVIEW_CARD_VANISHED_AFTER_INSERT)));
  }

  @Override
  public void update(final ReviewCard next) {
    final CardSchedule schedule = next.schedule();
    final int rows =
        cards.updateIfVersionMatches(
            next.id(),
            next.learnerId(),
            next.surface(),
            next.meaning(),
            next.note(),
            searchTextOf(next),
            next.topic() == null ? null : next.topic().name(),
            next.topicChoice().name(),
            json.writeValueAsString(next.topicSuggestions()),
            schedule.state().name(),
            next.suspendedAt(),
            next.buriedUntil(),
            schedule.dueAt(),
            schedule.stability(),
            schedule.difficulty(),
            schedule.reps(),
            schedule.lapses(),
            schedule.learningStep(),
            schedule.scheduledDays(),
            schedule.lastReviewedAt(),
            next.updatedAt(),
            next.version(),
            next.version() - 1);
    JdbcSupport.requireUpdated(rows, ReviewCard.AGGREGATE_TYPE, String.valueOf(next.id()));
  }

  @Override
  public void copyTranscriptReadings(final long transcriptId) {
    cards.copyReadings(transcriptId, null);
  }

  @Override
  public boolean applySortedTopic(
      final long id, final WordTopic topic, final List<WordTopic> suggestions) {
    return cards.applySortedTopic(
            id, topic == null ? null : topic.name(), json.writeValueAsString(suggestions))
        > 0;
  }

  @Override
  public boolean exists(final long id) {
    return cards.existsById(id);
  }

  @Override
  public void delete(final long id, final long learnerId) {
    sources.deleteOfCard(id, learnerId);
    cards.deleteOwned(id, learnerId);
  }

  @Override
  public List<ReviewCard> learningDue(
      final long learnerId,
      final Instant now,
      final Instant until,
      final CardFilter filter,
      final int limit) {
    final Query query = queueQuery(LEARNING_DUE, BY_DUE, learnerId, now, filter, limit);
    query.setParameter("until", until);
    return rows(query);
  }

  @Override
  public List<ReviewCard> reviewsDue(
      final long learnerId,
      final Instant now,
      final Instant before,
      final CardFilter filter,
      final int limit) {
    final Query query = queueQuery(REVIEWS_DUE, BY_DUE, learnerId, now, filter, limit);
    query.setParameter("before", before);
    return rows(query);
  }

  @Override
  public List<ReviewCard> newCards(
      final long learnerId,
      final CardType cardType,
      final Instant now,
      final CardFilter filter,
      final int limit) {
    final Query query = queueQuery(NEW_OF_TYPE, BY_AGE, learnerId, now, filter, limit);
    query.setParameter("cardType", cardType.name());
    return rows(query);
  }

  private Query queueQuery(
      final String condition,
      final String order,
      final long learnerId,
      final Instant now,
      final CardFilter filter,
      final int limit) {
    final StringBuilder sql = new StringBuilder(ACTIVE_CARDS).append(condition);
    if (filter.deckKind() != null) {
      sql.append(DECK_KIND);
    }
    if (filter.videoId() != null) {
      sql.append(VIDEO);
    }
    if (filter.lessonId() != null) {
      sql.append(LESSON);
    }
    if (filter.topic() != null) {
      sql.append(TOPIC);
    }
    if (filter.language() != null) {
      sql.append(LANGUAGE);
    }
    sql.append(order);

    final Query query = entityManager.createNativeQuery(sql.toString(), ReviewCardEntity.class);
    query.setParameter("learnerId", learnerId);
    query.setParameter("now", now);
    query.setParameter("limit", limit);
    if (filter.deckKind() != null) {
      query.setParameter("deckKind", filter.deckKind().name());
    }
    if (filter.videoId() != null) {
      query.setParameter("videoId", filter.videoId());
    }
    if (filter.lessonId() != null) {
      query.setParameter("lessonId", filter.lessonId());
    }
    if (filter.topic() != null) {
      query.setParameter("topic", filter.topic().name());
    }
    if (filter.language() != null) {
      query.setParameter("language", filter.language());
    }
    return query;
  }

  private List<ReviewCard> rows(final Query query) {
    final List<ReviewCard> result = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      result.add(toDomain((ReviewCardEntity) row));
    }
    return result;
  }

  private ReviewCard toDomain(final ReviewCardEntity row) {
    return ReviewEntities.toDomain(row, json);
  }

  private static String searchTextOf(final ReviewCard card) {
    return SearchText.ofParts(
        card.surface(),
        card.cardKey(),
        card.meaning(),
        String.join(PRONUNCIATION_SEPARATOR, card.pronunciation()));
  }
}
