package io.trellis.learningcontent.infrastructure.persistence.review;

import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.review.port.CardListFilter;
import io.trellis.learningcontent.application.review.port.CardSort;
import io.trellis.learningcontent.application.review.port.ReviewQueries;
import io.trellis.learningcontent.application.review.view.ReviewCardStateView;
import io.trellis.learningcontent.application.review.view.ReviewCardTotalsView;
import io.trellis.learningcontent.application.review.view.VideoSavedView;
import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.ReviewLog;
import io.trellis.learningcontent.domain.review.policy.ReviewLimits;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/**
 * Implements the review read port. The word list is one keyset query per page, whatever the
 * filters; the home's figures are one {@code GROUP BY} each.
 */
@Repository
@RequiredArgsConstructor
class JpaReviewQueries implements ReviewQueries {
  private static final String SELECT_OWN_CARDS = "SELECT c.* FROM review_card c WHERE TRUE";
  private static final String OWNED_BY_LEARNER = "c.learner_id = :learnerId";
  private static final String LEARNER = "learnerId";
  private static final String SEARCH = "c.search_text LIKE :search ESCAPE '\\'";
  private static final String SUSPENDED = "c.suspended_at IS NOT NULL";
  private static final String IN_STATE = "c.suspended_at IS NULL AND c.state = :state";
  private static final String OF_TYPE = "c.card_type = :cardType";
  private static final String OF_LESSON = "c.lesson_id = :lessonId";
  private static final String OF_DECK = "c.deck_kind = :deckKind";
  private static final String OF_VIDEO = "c.youtube_video_id = :videoId";
  private static final String NO_TOPIC = "c.card_type = 'WORD' AND c.topic IS NULL";
  private static final String OF_TOPIC = "c.card_type = 'WORD' AND c.topic = :topic";
  private static final String OF_LANGUAGE = "c.language = :language";
  private static final String FORGETFUL = "c.lapses >= :forgetful";
  private static final String LANGUAGE_SEPARATOR = ",";
  private static final String ANY_LANGUAGE = "";

  // list_due is "when next asked" with new cards last; (learner_id, list_due, id) serves it.
  private static final KeysetQuery BY_DUE =
      KeysetQuery.ascending(
          SortKey.of("c.list_due", KeyType.TIMESTAMP), SortKey.of("c.id", KeyType.LONG));
  private static final KeysetQuery BY_ADDED =
      KeysetQuery.descending(
          SortKey.of("c.created_at", KeyType.TIMESTAMP), SortKey.of("c.id", KeyType.LONG));
  private static final KeysetQuery BY_LAPSES =
      KeysetQuery.descending(
          SortKey.of("c.lapses", KeyType.LONG), SortKey.of("c.id", KeyType.LONG));
  private static final KeysetQuery BY_NAME =
      KeysetQuery.ascending(
          SortKey.of("c.surface", KeyType.STRING), SortKey.of("c.id", KeyType.LONG));

  private static final Map<CardSort, KeysetQuery> ORDERS = new EnumMap<>(CardSort.class);
  private static final Map<CardSort, Function<ReviewCardEntity, List<Object>>> KEYS =
      new EnumMap<>(CardSort.class);

  static {
    ORDERS.put(CardSort.DUE, BY_DUE);
    ORDERS.put(CardSort.ADDED, BY_ADDED);
    ORDERS.put(CardSort.LAPSES, BY_LAPSES);
    ORDERS.put(CardSort.NAME, BY_NAME);
    KEYS.put(CardSort.DUE, row -> List.of(row.getListDue(), row.getId()));
    KEYS.put(CardSort.ADDED, row -> List.of(row.getCreatedAt(), row.getId()));
    KEYS.put(CardSort.LAPSES, row -> List.of((long) row.getLapses(), row.getId()));
    KEYS.put(CardSort.NAME, row -> List.of(row.getSurface(), row.getId()));
  }

  private static final String SELECT_ANSWERS = "SELECT l.* FROM review_log l WHERE TRUE";
  private static final String ANSWERED_BY_LEARNER = "l.learner_id = :learnerId";
  private static final String ANSWERED_ON = "l.study_date = :day";
  private static final String NOT_UNDONE = "l.undone_at IS NULL";
  private static final KeysetQuery NEWEST_ANSWERS =
      KeysetQuery.descending(
          SortKey.of("l.reviewed_at", KeyType.TIMESTAMP), SortKey.of("l.id", KeyType.LONG));

  private static final String SCHEDULED = "c.suspended_at IS NULL AND c.state <> 'NEW'";

  // The forecast's rule: list_due is GREATEST(due_at, buried_until) for a card that is not new.
  private static final String DUE_ON_DAY =
      "GREATEST(CAST((c.list_due AT TIME ZONE :zone)"
          + StudyDaySql.SHIFT
          + " AS date), :today) = :day";
  private static final String DUE_FROM = "c.list_due >= :from";
  private static final String DUE_BEFORE = "c.list_due < :until";

  // Widens the index range around a study day; the exact day is decided by DUE_ON_DAY.
  private static final int RANGE_SLACK_DAYS = 2;

  @PersistenceContext private EntityManager entityManager;

  private final ReviewCardJpaRepository cards;
  private final ReviewLogJpaRepository logs;
  private final CursorCodec cursors;
  private final JsonMapper json;

  @Override
  public CursorPage<ReviewCard> page(
      final long learnerId,
      final CardListFilter filter,
      final CardSort sort,
      final String after,
      final int limit) {
    final KeysetQuery order = ORDERS.get(sort);
    FilteredSelect select =
        FilteredSelect.from(SELECT_OWN_CARDS).and(OWNED_BY_LEARNER).bind(LEARNER, learnerId);
    if (filter.search() != null && !filter.search().isBlank()) {
      select = select.and(SEARCH).bind("search", JdbcSupport.containsPattern(filter.search()));
    }
    if (filter.state() == ReviewCardStateView.SUSPENDED) {
      select = select.and(SUSPENDED);
    } else if (filter.state() != null) {
      select = select.and(IN_STATE).bind("state", filter.state().name());
    }
    if (filter.cardType() != null) {
      select = select.and(OF_TYPE).bind("cardType", filter.cardType().name());
    }
    if (filter.deckKind() != null) {
      select = select.and(OF_DECK).bind("deckKind", filter.deckKind().name());
    }
    if (filter.videoId() != null) {
      select = select.and(OF_VIDEO).bind("videoId", filter.videoId());
    }
    if (filter.lessonId() != null) {
      select = select.and(OF_LESSON).bind("lessonId", filter.lessonId());
    }
    if (filter.noTopic()) {
      select = select.and(NO_TOPIC);
    } else if (filter.topic() != null) {
      select = select.and(OF_TOPIC).bind("topic", filter.topic().name());
    }
    if (filter.language() != null && !filter.language().isBlank()) {
      select = select.and(OF_LANGUAGE).bind("language", filter.language());
    }
    if (filter.forgetful()) {
      select = select.and(FORGETFUL).bind("forgetful", ReviewLimits.FORGETFUL_LAPSES);
    }
    select = select.seek(order, decoded(after), limit);

    final List<ReviewCardEntity> rows = rows(select, ReviewCardEntity.class);
    return order
        .page(rows, limit, KEYS.get(sort), cursors)
        .map(row -> ReviewEntities.toDomain(row, json));
  }

  @Override
  public ReviewCardTotalsView totals(final long learnerId) {
    final ReviewCardJpaRepository.TotalsRow row =
        cards.totals(learnerId, ReviewLimits.MATURE_INTERVAL_DAYS, ReviewLimits.FORGETFUL_LAPSES);
    return new ReviewCardTotalsView(
        row.getNewCards().intValue(),
        row.getLearning().intValue(),
        row.getYoung().intValue(),
        row.getMature().intValue(),
        row.getSuspended().intValue(),
        row.getForgetful().intValue(),
        row.getTotal().intValue(),
        cards.languages(learnerId));
  }

  @Override
  public VideoSavedView savedInVideo(final long learnerId, final String videoId) {
    final List<VideoSavedView.SavedWordView> words =
        cards.wordsOfVideo(learnerId, videoId).stream()
            .map(
                row ->
                    new VideoSavedView.SavedWordView(
                        String.valueOf(row.getCardId()),
                        String.valueOf(row.getSourceId()),
                        row.getSurface(),
                        row.getLemma(),
                        row.getStartMs(),
                        row.getEndMs(),
                        row.getSentence(),
                        row.getMeaning(),
                        ReviewEntities.strings(row.getPronunciation(), json)))
            .toList();
    final List<VideoSavedView.SavedSentenceView> sentences =
        cards.sentencesOfVideo(learnerId, videoId).stream()
            .map(
                row ->
                    new VideoSavedView.SavedSentenceView(
                        String.valueOf(row.getId()),
                        row.getSegmentStartMs(),
                        row.getSegmentEndMs(),
                        row.getSurface(),
                        row.getMeaning(),
                        row.getReps() > 0 || row.getLastReviewedAt() != null))
            .toList();
    return new VideoSavedView(words, sentences);
  }

  @Override
  public List<TopicCounts> topicCounts(
      final long learnerId,
      final String language,
      final Instant now,
      final Instant learnAheadUntil,
      final Instant nextDayStart) {
    return cards
        .topicCounts(
            learnerId,
            language == null ? ANY_LANGUAGE : language,
            ReviewLimits.MATURE_INTERVAL_DAYS,
            now,
            learnAheadUntil,
            nextDayStart)
        .stream()
        .map(
            row ->
                new TopicCounts(
                    row.getTopic(),
                    row.getWords().intValue(),
                    row.getKnown().intValue(),
                    row.getLatestAt(),
                    row.getLanguages() == null
                        ? List.of()
                        : Arrays.stream(row.getLanguages().split(LANGUAGE_SEPARATOR))
                            .sorted()
                            .toList(),
                    row.getLearningDue().intValue(),
                    row.getReviewsDue().intValue(),
                    row.getFresh().intValue()))
        .toList();
  }

  @Override
  public List<DeckCounts> deckCounts(
      final long learnerId, final Instant now, final Instant nextDayStart) {
    return cards.deckCounts(learnerId, now, nextDayStart).stream()
        .map(
            row ->
                new DeckCounts(
                    DeckKind.valueOf(row.getKind()),
                    row.getKey(),
                    row.getTitle(),
                    row.getDue().intValue(),
                    row.getFresh().intValue(),
                    row.getTotal().intValue()))
        .toList();
  }

  @Override
  public List<DayCount> forecast(
      final long learnerId, final ZoneId timeZone, final LocalDate today, final int days) {
    final LocalDate end = today.plusDays(days);
    return cards.forecast(learnerId, timeZone.getId(), today).stream()
        .filter(row -> row.getDay().isBefore(end))
        .map(row -> new DayCount(row.getDay(), row.getCount().intValue()))
        .toList();
  }

  @Override
  public Set<LocalDate> studyDays(final long learnerId, final LocalDate from, final LocalDate to) {
    return logs.studyDays(learnerId, from, to).stream()
        .map(ReviewLogJpaRepository.StudyDayRow::getDay)
        .collect(Collectors.toSet());
  }

  @Override
  public RetentionCounts retention(final long learnerId, final LocalDate from, final LocalDate to) {
    final ReviewLogJpaRepository.RetentionRow row = logs.retention(learnerId, from, to);
    return new RetentionCounts(row.getAnswers().intValue(), row.getKnown().intValue());
  }

  @Override
  public Double medianAnswerMs(final long learnerId, final int newest) {
    return logs.medianDurationMs(learnerId, newest);
  }

  @Override
  public List<DayAnswers> answersByDay(
      final long learnerId, final LocalDate from, final LocalDate to) {
    return logs.answersByDay(learnerId, from, to).stream()
        .map(
            row ->
                new DayAnswers(
                    row.getDay(),
                    row.getAnswers().intValue(),
                    row.getAgain().intValue(),
                    row.getHard().intValue(),
                    row.getGood().intValue(),
                    row.getEasy().intValue(),
                    row.getDurationMs()))
        .toList();
  }

  @Override
  public CursorPage<ReviewLog> answersOn(
      final long learnerId, final LocalDate day, final String after, final int limit) {
    final FilteredSelect select =
        FilteredSelect.from(SELECT_ANSWERS)
            .and(ANSWERED_BY_LEARNER)
            .bind(LEARNER, learnerId)
            .and(ANSWERED_ON)
            .bind("day", day)
            .and(NOT_UNDONE)
            .seek(NEWEST_ANSWERS, decoded(after), limit);
    final List<ReviewLogEntity> rows = rows(select, ReviewLogEntity.class);
    return NEWEST_ANSWERS
        .page(rows, limit, row -> List.of(row.getReviewedAt(), row.getId()), cursors)
        .map(row -> ReviewEntities.toDomain(row, json));
  }

  @Override
  public Set<Long> existingCards(final long learnerId, final Collection<Long> cardIds) {
    return cardIds.isEmpty() ? Set.of() : Set.copyOf(cards.ownedIds(learnerId, cardIds));
  }

  @Override
  public CursorPage<ReviewCard> dueOn(
      final long learnerId,
      final ZoneId timeZone,
      final LocalDate today,
      final LocalDate day,
      final String after,
      final int limit) {
    FilteredSelect select =
        FilteredSelect.from(SELECT_OWN_CARDS)
            .and(OWNED_BY_LEARNER)
            .bind(LEARNER, learnerId)
            .and(SCHEDULED)
            .and(DUE_BEFORE)
            .bind("until", StudyDay.start(day.plusDays(1 + RANGE_SLACK_DAYS), timeZone))
            .and(DUE_ON_DAY)
            .bind("zone", timeZone.getId())
            .bind("today", today)
            .bind("day", day);
    // Today also holds everything overdue, so only a later day has a lower bound.
    if (day.isAfter(today)) {
      select =
          select
              .and(DUE_FROM)
              .bind("from", StudyDay.start(day.minusDays(RANGE_SLACK_DAYS), timeZone));
    }
    select = select.seek(BY_DUE, decoded(after), limit);

    final List<ReviewCardEntity> rows = rows(select, ReviewCardEntity.class);
    return BY_DUE
        .page(rows, limit, KEYS.get(CardSort.DUE), cursors)
        .map(row -> ReviewEntities.toDomain(row, json));
  }

  private Cursor decoded(final String after) {
    return after == null ? null : cursors.decode(after);
  }

  private <T> List<T> rows(final FilteredSelect select, final Class<T> type) {
    final Query query = entityManager.createNativeQuery(select.sql(), type);
    select.parameters().forEach(query::setParameter);
    final List<T> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add(type.cast(row));
    }
    return rows;
  }
}
