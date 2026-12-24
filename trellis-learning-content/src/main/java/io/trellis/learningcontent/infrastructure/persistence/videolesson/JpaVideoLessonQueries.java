package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonFilter;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonQueries;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonCardView;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonTotalsView;
import io.trellis.learningcontent.domain.review.policy.SearchText;
import io.trellis.learningcontent.domain.videolesson.value.LessonSort;
import io.trellis.learningcontent.domain.videolesson.value.LessonStatus;
import io.trellis.platform.error.PlatformMessages;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * The teacher's list is one keyset statement however many lessons there are. A title can be too
 * long for a cursor, so in the title order the cursor names the last lesson and its title is read
 * back.
 */
@Repository
@RequiredArgsConstructor
class JpaVideoLessonQueries implements VideoLessonQueries {
  private static final String SELECT_LESSONS = "SELECT l.* FROM video_lesson l WHERE TRUE";
  private static final String OWNED = "l.owner_id = :ownerId";
  private static final String MATCHES = "l.search_text LIKE :query ESCAPE '\\'";
  private static final String IN_LANGUAGE = "l.language = :language";
  private static final String NEVER_SAVED = "l.latest_revision = 0";
  private static final String SAVED = "l.latest_revision > 0";
  private static final String OWNER_PARAMETER = "ownerId";
  private static final String QUERY_PARAMETER = "query";
  private static final String LANGUAGE_PARAMETER = "language";

  // (owner_id, updated_at DESC, id DESC) is the index that serves this order.
  private static final KeysetQuery RECENT_FIRST =
      KeysetQuery.descending(
          SortKey.of("l.updated_at", KeyType.TIMESTAMP), SortKey.of("l.id", KeyType.LONG));

  private static final KeysetQuery BY_TITLE =
      KeysetQuery.ascending(
          SortKey.of("l.title", KeyType.STRING), SortKey.of("l.id", KeyType.LONG));

  @PersistenceContext private EntityManager entityManager;

  private final VideoLessonJpaRepository lessons;
  private final CursorCodec cursors;

  @Override
  public CursorPage<VideoLessonCardView> page(final long ownerId, final VideoLessonFilter filter) {
    final boolean byTitle = filter.sort() == LessonSort.TITLE;
    final KeysetQuery order = byTitle ? BY_TITLE : RECENT_FIRST;
    final Cursor cursor = cursorOf(ownerId, filter.after(), byTitle);
    final FilteredSelect select = select(ownerId, filter).seek(order, cursor, filter.first());
    final Query query = entityManager.createNativeQuery(select.sql(), VideoLessonEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<VideoLessonEntity> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((VideoLessonEntity) row);
    }

    final CursorPage<VideoLessonEntity> page =
        byTitle
            ? CursorPage.fromLookahead(
                rows, filter.first(), row -> Cursor.of(String.valueOf(row.getId())), cursors)
            : order.page(
                rows, filter.first(), row -> List.of(row.getUpdatedAt(), row.getId()), cursors);
    return page.map(VideoLessonEntities::toVideoLessonCardView);
  }

  /** The position after which the page starts, or null for the first page. */
  private Cursor cursorOf(final long ownerId, final String after, final boolean byTitle) {
    if (after == null) {
      return null;
    }
    final Cursor cursor = cursors.decode(after);
    if (!byTitle) {
      return cursor;
    }
    final long id = anchorOf(cursor);
    // A draft that was discarded since the last page takes its position with it.
    final String title = lessons.findTitle(id, ownerId).orElseThrow(JpaVideoLessonQueries::invalid);
    return Cursor.of(title, String.valueOf(id));
  }

  private static long anchorOf(final Cursor cursor) {
    if (cursor.keys().size() != 1) {
      throw invalid();
    }
    try {
      return Long.parseLong(cursor.key(0));
    } catch (NumberFormatException malformed) {
      throw invalid();
    }
  }

  private static TrellisException invalid() {
    return new TrellisException(PlatformErrorCode.INVALID_CURSOR, PlatformMessages.CURSOR_INVALID);
  }

  @Override
  public VideoLessonTotalsView totals(final long ownerId) {
    final List<VideoLessonJpaRepository.LanguageCount> counts = lessons.countByLanguage(ownerId);
    return new VideoLessonTotalsView(
        counts.stream().mapToInt(count -> Math.toIntExact(count.getLessons())).sum(),
        counts.stream().map(VideoLessonJpaRepository.LanguageCount::getLanguage).toList());
  }

  private static FilteredSelect select(final long ownerId, final VideoLessonFilter filter) {
    final FilteredSelect select =
        FilteredSelect.from(SELECT_LESSONS)
            .and(OWNED)
            .bind(OWNER_PARAMETER, ownerId)
            .andIfPresent(IN_LANGUAGE, LANGUAGE_PARAMETER, filter.language());
    if (filter.status() != null) {
      select.and(filter.status() == LessonStatus.DRAFT ? NEVER_SAVED : SAVED);
    }
    final String needle = filter.query() == null ? "" : SearchText.of(filter.query());
    if (!needle.isEmpty()) {
      select.and(MATCHES).bind(QUERY_PARAMETER, JdbcSupport.containsPattern(needle));
    }
    return select;
  }
}
