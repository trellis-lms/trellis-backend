package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.application.video.port.PracticeHistoryQueries;
import io.trellis.learningcontent.application.video.view.PracticeHistoryEntryView;
import io.trellis.learningcontent.domain.video.model.PracticeAnswer;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Implements the practice-history read port. A page is one keyset statement and the latest-per-
 * segment read is one {@code DISTINCT ON} statement, however many answers the learner holds.
 */
@Repository
@RequiredArgsConstructor
class JpaPracticeHistoryQueries implements PracticeHistoryQueries {
  private static final String SELECT_OWN_ANSWERS =
      "SELECT a.* FROM video_practice_answer a WHERE TRUE";
  private static final String OWNED_BY_LEARNER = "a.learner_id = :learnerId";
  private static final String LEARNER_PARAMETER = "learnerId";
  private static final String OF_VIDEO = "a.youtube_video_id = :videoId";
  private static final String VIDEO_PARAMETER = "videoId";
  private static final String OF_KIND = "a.exercise_kind = :kind";
  private static final String KIND_PARAMETER = "kind";

  // (learner_id, answered_at DESC, id DESC) is the index that serves this order; with a video
  // filter the (learner_id, youtube_video_id, answered_at DESC) index narrows the same rows.
  private static final KeysetQuery NEWEST_FIRST =
      KeysetQuery.descending(
          SortKey.of("a.answered_at", KeyType.TIMESTAMP), SortKey.of("a.id", KeyType.LONG));

  @PersistenceContext private EntityManager entityManager;

  private final VideoPracticeAnswerJpaRepository answers;
  private final CursorCodec cursors;
  private final VideoPracticeBlankJpaRepository blanks;

  @Override
  public CursorPage<PracticeHistoryEntryView> page(
      final Long learnerId,
      final YoutubeVideoId videoId,
      final PracticeExerciseKind kind,
      final String after,
      final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(SELECT_OWN_ANSWERS)
            .and(OWNED_BY_LEARNER)
            .bind(LEARNER_PARAMETER, learnerId)
            .andIfPresent(OF_VIDEO, VIDEO_PARAMETER, videoId, YoutubeVideoId::value)
            .andIfPresent(OF_KIND, KIND_PARAMETER, kind, PracticeExerciseKind::name)
            .seek(NEWEST_FIRST, cursor, limit);

    final Query query =
        entityManager.createNativeQuery(select.sql(), VideoPracticeAnswerEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<VideoPracticeAnswerEntity> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((VideoPracticeAnswerEntity) row);
    }

    final Map<Long, List<String>> words = typedBlanks(rows);
    return NEWEST_FIRST
        .page(rows, limit, row -> List.of(row.getAnsweredAt(), row.getId()), cursors)
        .map(row -> toView(row, words));
  }

  @Override
  public List<PracticeHistoryEntryView> latestPerSegment(
      final Long learnerId, final YoutubeVideoId videoId) {
    final List<VideoPracticeAnswerEntity> rows =
        answers.latestPerSegment(learnerId, videoId.value(), MAX_LATEST);
    final Map<Long, List<String>> words = typedBlanks(rows);
    return rows.stream().map(row -> toView(row, words)).toList();
  }

  /** The words typed into the blanks of the fill-in answers among {@code rows}, in one read. */
  private Map<Long, List<String>> typedBlanks(final List<VideoPracticeAnswerEntity> rows) {
    final List<Long> filled =
        rows.stream()
            .filter(row -> row.getExerciseKind() == PracticeExerciseKind.FILL_BLANK)
            .map(VideoPracticeAnswerEntity::getId)
            .toList();
    if (filled.isEmpty()) {
      return Map.of();
    }
    return blanks.ofAnswers(filled).stream()
        .collect(
            Collectors.groupingBy(
                VideoPracticeBlankEntity::getAnswerId,
                Collectors.mapping(VideoPracticeBlankEntity::getTyped, Collectors.toList())));
  }

  private static PracticeHistoryEntryView toView(
      final VideoPracticeAnswerEntity row, final Map<Long, List<String>> words) {
    return new PracticeHistoryEntryView(
        String.valueOf(row.getId()),
        row.getYoutubeVideoId(),
        row.getTranscriptId() == null ? null : String.valueOf(row.getTranscriptId()),
        row.getLanguage(),
        row.getExerciseKind(),
        row.getSegmentStartMs(),
        row.getSegmentEndMs(),
        row.getSentence(),
        PracticeAnswer.given(
            row.getExerciseKind(),
            row.getTypedText(),
            words.getOrDefault(row.getId(), List.of()),
            row.getSelfRating()),
        row.getCorrectCount(),
        row.getTotalCount(),
        row.getScore(),
        row.getAnsweredAt());
  }
}
