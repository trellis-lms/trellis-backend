package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonFilter;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonQueries;
import io.trellis.learningcontent.domain.review.policy.SearchText;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.value.LessonSort;
import io.trellis.learningcontent.domain.videolesson.value.LessonStatusFilter;
import io.trellis.platform.error.PlatformMessages;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.hibernate.query.NativeQuery;
import org.springframework.stereotype.Repository;

/**
 * The teacher's list is one keyset statement however many lessons there are. Each sort key is a
 * column of the inner select, all running the same way, so a row comparison seeks past the cursor.
 * A title can be too long for a cursor, so in the title order the cursor names the last lesson and
 * its title is read back.
 */
@Repository
@RequiredArgsConstructor
class JpaVideoLessonQueries implements VideoLessonQueries {
  // Sorts lessons without a due date ahead after every one that has it.
  private static final Instant NO_DUE_DATE = Instant.parse("9999-12-31T00:00:00Z");
  private static final String NEXT_DUE_COLUMN = "next_due";
  private static final String SELECT_LESSONS =
      """
      SELECT k.* FROM (
        SELECT l.*,
               COALESCE(
                   (SELECT min(a.due_at) FROM video_assignment a
                     WHERE a.lesson_id = l.id AND a.due_at > :now
                       AND a.cancelled_at IS NULL),
                   TIMESTAMPTZ '9999-12-31 00:00:00+00') AS next_due,
               -(EXTRACT(EPOCH FROM l.updated_at) * 1000000)::bigint AS newest_key,
               -l.id AS id_key,
               EXISTS (SELECT 1 FROM video_assignment a
                        WHERE a.lesson_id = l.id AND a.cancelled_at IS NULL) AS given
          FROM video_lesson l
         WHERE l.owner_id = :ownerId
      ) k
      WHERE TRUE\
      """;
  private static final String IN_LANGUAGE = "k.language = :language";
  private static final String MATCHES =
      """
      (k.search_text LIKE :pattern ESCAPE '\\'
       OR EXISTS (SELECT 1 FROM video_assignment a
                    JOIN video_assignment_class c ON c.assignment_id = a.id
                   WHERE a.lesson_id = k.id AND a.cancelled_at IS NULL
                     AND c.class_id = ANY(:classIds)))\
      """;
  private static final String DRAFT = "k.latest_revision = 0";
  private static final String UNASSIGNED = "k.latest_revision > 0 AND NOT k.given";
  private static final String ACTIVE = "k.next_due < TIMESTAMPTZ '9999-12-31 00:00:00+00'";
  private static final String ENDED =
      "k.given AND k.next_due = TIMESTAMPTZ '9999-12-31 00:00:00+00'";
  private static final String OVERDUE = "k.id = ANY(:overdueIds)";

  // (owner_id, updated_at DESC, id DESC) is the index that narrows these to one teacher.
  private static final KeysetQuery RECENT_FIRST =
      KeysetQuery.descending(
          SortKey.of("k.updated_at", KeyType.TIMESTAMP), SortKey.of("k.id", KeyType.LONG));
  private static final KeysetQuery BY_TITLE =
      KeysetQuery.ascending(
          SortKey.of("k.title", KeyType.STRING), SortKey.of("k.id", KeyType.LONG));
  private static final KeysetQuery BY_DUE_DATE =
      KeysetQuery.ascending(
          SortKey.of("k.next_due", KeyType.TIMESTAMP),
          SortKey.of("k.newest_key", KeyType.LONG),
          SortKey.of("k.id_key", KeyType.LONG));

  @PersistenceContext private EntityManager entityManager;

  private final VideoLessonJpaRepository lessons;
  private final CursorCodec cursors;

  private record Row(VideoLessonEntity lesson, Instant nextDue) {}

  @Override
  public CursorPage<VideoLesson> page(
      final long ownerId,
      final VideoLessonFilter filter,
      final Collection<Long> namedClassIds,
      final Collection<Long> overdueIds,
      final Instant now) {
    final KeysetQuery order =
        switch (filter.sort()) {
          case UPDATED -> RECENT_FIRST;
          case DUE -> BY_DUE_DATE;
          case TITLE -> BY_TITLE;
        };
    final FilteredSelect select =
        select(ownerId, filter, namedClassIds, overdueIds, now)
            .seek(order, cursorOf(ownerId, filter), filter.first());

    final NativeQuery<?> query =
        entityManager
            .createNativeQuery(select.sql())
            .unwrap(NativeQuery.class)
            .addEntity("k", VideoLessonEntity.class)
            .addScalar(NEXT_DUE_COLUMN, Instant.class);
    select.parameters().forEach(query::setParameter);
    final List<Row> rows = new ArrayList<>();
    for (final Object result : query.getResultList()) {
      final Object[] columns = (Object[]) result;
      rows.add(new Row((VideoLessonEntity) columns[0], (Instant) columns[1]));
    }

    return pageOf(rows, filter, order).map(row -> VideoLessonEntities.toDomain(row.lesson()));
  }

  private CursorPage<Row> pageOf(
      final List<Row> rows, final VideoLessonFilter filter, final KeysetQuery order) {
    return switch (filter.sort()) {
      case UPDATED ->
          order.page(
              rows,
              filter.first(),
              row -> List.of(row.lesson().getUpdatedAt(), row.lesson().getId()),
              cursors);
      case DUE ->
          order.page(
              rows,
              filter.first(),
              row ->
                  List.of(
                      row.nextDue(),
                      -ChronoUnit.MICROS.between(Instant.EPOCH, row.lesson().getUpdatedAt()),
                      -row.lesson().getId()),
              cursors);
      case TITLE ->
          CursorPage.fromLookahead(
              rows,
              filter.first(),
              row -> Cursor.of(String.valueOf(row.lesson().getId())),
              cursors);
    };
  }

  private static FilteredSelect select(
      final long ownerId,
      final VideoLessonFilter filter,
      final Collection<Long> namedClassIds,
      final Collection<Long> overdueIds,
      final Instant now) {
    final FilteredSelect select =
        FilteredSelect.from(SELECT_LESSONS)
            .bind("ownerId", ownerId)
            .bind("now", now)
            .andIfPresent(IN_LANGUAGE, "language", filter.language());
    final LessonStatusFilter status = filter.status();
    if (status != null) {
      switch (status) {
        case DRAFT -> select.and(DRAFT);
        case UNASSIGNED -> select.and(UNASSIGNED);
        case ACTIVE -> select.and(ACTIVE);
        case ENDED -> select.and(ENDED);
        case OVERDUE -> select.and(OVERDUE).bind("overdueIds", overdueIds.toArray(Long[]::new));
      }
    }
    final String needle = filter.query() == null ? "" : SearchText.of(filter.query());
    if (!needle.isEmpty()) {
      select
          .and(MATCHES)
          .bind("pattern", JdbcSupport.containsPattern(needle))
          .bind("classIds", namedClassIds.toArray(Long[]::new));
    }
    return select;
  }

  /** The position after which the page starts, or null for the first page. */
  private Cursor cursorOf(final long ownerId, final VideoLessonFilter filter) {
    if (filter.after() == null) {
      return null;
    }
    final Cursor cursor = cursors.decode(filter.after());
    if (filter.sort() != LessonSort.TITLE) {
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
}
