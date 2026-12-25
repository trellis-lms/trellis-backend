package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.common.error.CommonMessages;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.videolesson.port.AssignmentStudentQueries;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.Tuple;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** The cursor holds no name: it holds the last row's student, and the name is looked up again. */
@Repository
@RequiredArgsConstructor
class JpaAssignmentStudentQueries implements AssignmentStudentQueries {
  private static final KeysetQuery KEYSET =
      KeysetQuery.ascending(
          SortKey.of("sort_name", KeyType.STRING), SortKey.of("student_id", KeyType.LONG));
  /*
   * The statuses are not worked out here: they come in from AssignmentRosters and RosterStatus, the
   * statement only filters, orders and cuts them. VideoListRulesTest holds the route to that.
   */
  private static final String ROSTER =
      """
      SELECT g.student_id
        FROM (SELECT s.student_id, s.sort_name COLLATE "C" AS sort_name, s.status
                FROM unnest(CAST(:studentIds AS bigint[]), CAST(:sortNames AS text[]),
                            CAST(:statuses AS text[]))
                       AS s(student_id, sort_name, status)) g
       WHERE TRUE
      """;
  private static final String NAME_HAS = "position(:text IN g.sort_name) > 0";
  private static final String STATUS_IS = "g.status = :status";
  private static final String KEY_COLUMN = "student_id";

  @PersistenceContext private EntityManager entityManager;

  private final CursorCodec cursors;

  @Override
  public CursorPage<Long> page(
      final List<Seat> seats,
      final String text,
      final RosterStatus status,
      final String after,
      final int limit) {
    final Cursor cursor = after == null ? null : positionOf(cursors.decode(after), seats);
    final FilteredSelect select =
        FilteredSelect.from(ROSTER)
            .bind("studentIds", seats.stream().map(Seat::studentId).toArray(Long[]::new))
            .bind("sortNames", seats.stream().map(Seat::sortName).toArray(String[]::new))
            .bind(
                "statuses", seats.stream().map(seat -> seat.status().name()).toArray(String[]::new))
            .andIfPresent(NAME_HAS, "text", text)
            .andIfPresent(STATUS_IS, "status", status, Enum::name)
            .seek(KEYSET, cursor, limit);
    final Query query = entityManager.createNativeQuery(select.sql(), Tuple.class);
    select.parameters().forEach(query::setParameter);

    final List<Long> ids = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      ids.add(((Tuple) row).get(KEY_COLUMN, Number.class).longValue());
    }
    return CursorPage.fromLookahead(ids, limit, id -> new Cursor(List.of(id.toString())), cursors);
  }

  /** The stored cursor with the last row's name put back before the student. */
  private static Cursor positionOf(final Cursor cursor, final List<Seat> seats) {
    if (cursor.keys().size() != 1) {
      throw invalidCursor();
    }
    final String studentId = cursor.key(0);
    return seats.stream()
        .filter(seat -> String.valueOf(seat.studentId()).equals(studentId))
        .findFirst()
        .map(seat -> new Cursor(List.of(seat.sortName(), studentId)))
        .orElseThrow(JpaAssignmentStudentQueries::invalidCursor);
  }

  private static TrellisException invalidCursor() {
    return new TrellisException(
        PlatformErrorCode.INVALID_CURSOR, CommonMessages.CURSOR_INVALID_OR_EXPIRED);
  }
}
