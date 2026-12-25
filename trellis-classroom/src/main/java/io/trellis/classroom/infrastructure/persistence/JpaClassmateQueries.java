package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.application.teachingclass.port.ClassmateQueries;
import io.trellis.common.error.CommonMessages;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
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

/**
 * The cursor holds no name and no user id: it holds the last row's place in the class, and the name
 * is looked up again.
 */
@Repository
@RequiredArgsConstructor
class JpaClassmateQueries implements ClassmateQueries {
  private static final KeysetQuery KEYSET =
      KeysetQuery.ascending(
          SortKey.of("sort_name", KeyType.STRING), SortKey.of("member_id", KeyType.LONG));
  private static final String CLASSMATES =
      """
      SELECT g.member_id
        FROM (SELECT s.member_id, s.sort_name COLLATE "C" AS sort_name
                FROM unnest(CAST(:memberIds AS bigint[]), CAST(:sortNames AS text[]))
                       AS s(member_id, sort_name)) g
       WHERE TRUE
      """;
  private static final String NAME_HAS = "position(:text IN g.sort_name) > 0";
  private static final String KEY_COLUMN = "member_id";

  @PersistenceContext private EntityManager entityManager;

  private final CursorCodec cursors;

  @Override
  public CursorPage<Long> page(
      final List<Seat> seats, final String text, final String after, final int limit) {
    final Cursor cursor = after == null ? null : positionOf(cursors.decode(after), seats);
    final FilteredSelect select =
        FilteredSelect.from(CLASSMATES)
            .bind("memberIds", seats.stream().map(Seat::memberId).toArray(Long[]::new))
            .bind("sortNames", seats.stream().map(Seat::sortName).toArray(String[]::new))
            .andIfPresent(NAME_HAS, "text", text)
            .seek(KEYSET, cursor, limit);
    final Query query = entityManager.createNativeQuery(select.sql(), Tuple.class);
    select.parameters().forEach(query::setParameter);

    final List<Long> ids = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      ids.add(((Tuple) row).get(KEY_COLUMN, Number.class).longValue());
    }
    return CursorPage.fromLookahead(ids, limit, id -> new Cursor(List.of(id.toString())), cursors);
  }

  /** The stored cursor with the last row's name put back before the place. */
  private static Cursor positionOf(final Cursor cursor, final List<Seat> seats) {
    if (cursor.keys().size() != 1) {
      throw invalidCursor();
    }
    final String memberId = cursor.key(0);
    return seats.stream()
        .filter(seat -> String.valueOf(seat.memberId()).equals(memberId))
        .findFirst()
        .map(seat -> new Cursor(List.of(seat.sortName(), memberId)))
        .orElseThrow(JpaClassmateQueries::invalidCursor);
  }

  private static TrellisException invalidCursor() {
    return new TrellisException(
        PlatformErrorCode.INVALID_CURSOR, CommonMessages.CURSOR_INVALID_OR_EXPIRED);
  }
}
