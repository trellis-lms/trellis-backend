package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.application.round.port.ParticipantFilter;
import io.trellis.assessment.application.round.port.ParticipantQueries;
import io.trellis.assessment.application.round.port.ParticipantScope;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.Taker;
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
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Native SQL over {@link ParticipantStatement}. The cursor holds no name: it holds the last row's
 * seat, and the name is looked up again.
 */
@Repository
@RequiredArgsConstructor
class JpaParticipantQueries implements ParticipantQueries {
  private static final KeysetQuery KEYSET =
      KeysetQuery.ascending(
          SortKey.of("sort_name", KeyType.STRING), SortKey.of("seat_key", KeyType.LONG));
  private static final String ROWS = "SELECT g.seat_key FROM (%s) g WHERE TRUE";
  private static final String COUNT = "SELECT count(*) AS seat_key FROM (%s) g WHERE TRUE";
  private static final String KEY_COLUMN = "seat_key";
  private static final String WITHIN = "g.seat_key = ANY(CAST(:within AS bigint[]))";
  private static final String ENTRY_IS = "g.entry = :entry";
  private static final String STATUS_IN = "g.status = ANY(CAST(:statuses AS text[]))";
  private static final String PAPER_IN = "g.paper_status = ANY(CAST(:paperStatuses AS text[]))";
  private static final String NOT_VOIDED = "NOT g.voided";

  @PersistenceContext private EntityManager entityManager;

  private final CursorCodec cursors;

  @Override
  public CursorPage<Taker> page(
      final ParticipantScope scope,
      final ParticipantFilter filter,
      final String after,
      final int limit) {
    final Cursor cursor = after == null ? null : positionOf(cursors.decode(after), scope);
    final FilteredSelect select = select(ROWS, scope, filter).seek(KEYSET, cursor, limit);

    final CursorPage<Long> page =
        CursorPage.fromLookahead(
            run(select), limit, key -> new Cursor(List.of(key.toString())), cursors);
    return page.map(Taker::ofSeatKey);
  }

  @Override
  public Set<Taker> matching(final ParticipantScope scope, final ParticipantFilter filter) {
    return run(select(ROWS, scope, filter)).stream()
        .map(Taker::ofSeatKey)
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  @Override
  public int count(final ParticipantScope scope, final ParticipantFilter filter) {
    return run(select(COUNT, scope, filter)).getFirst().intValue();
  }

  private List<Long> run(final FilteredSelect select) {
    final Query query = entityManager.createNativeQuery(select.sql(), Tuple.class);
    select.parameters().forEach(query::setParameter);
    final List<Long> values = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      values.add(((Tuple) row).get(KEY_COLUMN, Number.class).longValue());
    }
    return values;
  }

  private static FilteredSelect select(
      final String outer, final ParticipantScope scope, final ParticipantFilter filter) {
    final List<Map.Entry<Taker, String>> seats = List.copyOf(scope.sortNames().entrySet());
    final FilteredSelect select =
        FilteredSelect.from(outer.formatted(ParticipantStatement.SEATS))
            .bind("roundId", scope.roundId())
            .bind("overdueBefore", scope.now().minus(ExamAttempt.GRACE))
            .bind("idle", scope.idle().name())
            .bind("seatKeys", keysOf(seats.stream().map(Map.Entry::getKey).toList()))
            .bind("sortNames", seats.stream().map(Map.Entry::getValue).toArray(String[]::new))
            .andIfPresent(WITHIN, "within", filter.within(), JpaParticipantQueries::keysOf)
            .andIfPresent(ENTRY_IS, "entry", filter.entry(), Enum::name)
            .andIfPresent(
                STATUS_IN, "statuses", orNull(filter.statuses()), JpaParticipantQueries::namesOf)
            .andIfPresent(
                PAPER_IN,
                "paperStatuses",
                orNull(filter.paperStatuses()),
                JpaParticipantQueries::namesOf);
    if (filter.withoutVoided()) {
      select.and(NOT_VOIDED);
    }
    return select;
  }

  private static Long[] keysOf(final Collection<Taker> takers) {
    return takers.stream().map(Taker::seatKey).toArray(Long[]::new);
  }

  private static String[] namesOf(final Set<? extends Enum<?>> values) {
    return values.stream().map(Enum::name).toArray(String[]::new);
  }

  private static <E extends Enum<E>> Set<E> orNull(final Set<E> values) {
    return values == null || values.isEmpty() ? null : values;
  }

  /** The stored cursor with the last row's name put back before the seat. */
  private static Cursor positionOf(final Cursor cursor, final ParticipantScope scope) {
    if (cursor.keys().size() != 1) {
      throw invalidCursor();
    }
    final String seatKey = cursor.key(0);
    final String sortName;
    try {
      sortName = scope.sortNames().get(Taker.ofSeatKey(Long.parseLong(seatKey)));
    } catch (NumberFormatException notANumber) {
      throw invalidCursor();
    }
    if (sortName == null) {
      throw invalidCursor();
    }
    return new Cursor(List.of(sortName, seatKey));
  }

  private static TrellisException invalidCursor() {
    return new TrellisException(
        PlatformErrorCode.INVALID_CURSOR, CommonMessages.CURSOR_INVALID_OR_EXPIRED);
  }
}
