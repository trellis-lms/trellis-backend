package io.trellis.assessment.infrastructure.persistence.attempt;

import io.trellis.assessment.application.attempt.port.DeviceMonitorFilter;
import io.trellis.assessment.application.attempt.port.DeviceMonitorQueries;
import io.trellis.assessment.domain.attempt.model.DeviceEventKind;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.Tuple;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaDeviceMonitorQueries implements DeviceMonitorQueries {
  private static final KeysetQuery KEYSET =
      KeysetQuery.descending(
          SortKey.of("created_at", KeyType.TIMESTAMP), SortKey.of("id", KeyType.LONG));

  private static final String EVENTS =
      """
      SELECT e.id, e.created_at, e.kind, e.student_id, e.guest_id, e.round_id, r.name AS round_name,
             r.owner_id, e.actor_id, e.reason, COALESCE(e.student_id, -e.guest_id) AS seat_key
        FROM exam_device_event e
        JOIN exam_round r ON r.id = e.round_id
      """;

  /* A restricted or voided paper stays RUNNING but can no longer be written, so it is no lock. */
  private static final String LOCKS =
      """
      SELECT b.id, b.created_at, b.attempt_id, a.student_id, a.guest_id, a.round_id,
             r.name AS round_name, r.owner_id, a.started_at, a.deadline_at, b.recovery_granted_at,
             COALESCE(a.student_id, -a.guest_id) AS seat_key
        FROM exam_attempt_binding b
        JOIN exam_attempt a ON a.id = b.attempt_id
        JOIN exam_round r ON r.id = a.round_id
       WHERE a.state = 'RUNNING' AND a.deadline_at > :overdueBefore
         AND r.state IN ('SCHEDULED', 'OPEN')
         AND NOT EXISTS (
               SELECT 1 FROM exam_round_participant p
                WHERE p.round_id = a.round_id
                  AND COALESCE(p.student_id, -p.guest_id) = COALESCE(a.student_id, -a.guest_id)
                  AND (p.restricted_at IS NOT NULL OR p.invalidated_at IS NOT NULL))
      """;

  private static final String PAGE = "SELECT g.* FROM (%s) g WHERE TRUE";
  private static final String PEOPLE =
      "SELECT DISTINCT g.student_id, g.guest_id FROM (%s) g WHERE TRUE";
  private static final String OWNED_BY = "g.owner_id = :ownerId";
  private static final String OF_ROUND = "g.round_id = :roundId";
  private static final String ROUND_NAMED = "g.round_name ILIKE :roundName";
  private static final String SEAT_IN = "g.seat_key = ANY(CAST(:seatKeys AS bigint[]))";
  private static final String OF_KIND = "g.kind = :kind";
  private static final String FROM = "g.created_at >= :from";
  private static final String TO = "g.created_at < :to";
  private static final String CLASSES =
      "SELECT c.round_id, c.class_id FROM exam_round_class c"
          + " WHERE c.round_id = ANY(CAST(:roundIds AS bigint[]))";

  @PersistenceContext private EntityManager entityManager;

  private final CursorCodec cursors;

  @Override
  public CursorPage<EventRow> events(
      final DeviceMonitorFilter filter, final String after, final int limit) {
    final FilteredSelect select =
        eventRows(PAGE, filter)
            .andIfPresent(SEAT_IN, "seatKeys", filter.seatKeys(), keys -> keys.toArray(Long[]::new))
            .andIfPresent(OF_KIND, "kind", filter.kind(), Enum::name)
            .andIfPresent(FROM, "from", filter.from(), time -> time)
            .andIfPresent(TO, "to", filter.to(), time -> time)
            .seek(KEYSET, decode(after), limit);
    return page(run(select), limit)
        .map(
            row ->
                new EventRow(
                    idOf(row, "id"),
                    instantOf(row, "created_at"),
                    DeviceEventKind.valueOf(row.get("kind", String.class)),
                    takerOf(row),
                    idOf(row, "round_id"),
                    row.get("round_name", String.class),
                    idOf(row, "actor_id"),
                    row.get("reason", String.class)));
  }

  @Override
  public CursorPage<LockRow> locks(
      final DeviceMonitorFilter filter, final Instant now, final String after, final int limit) {
    final FilteredSelect select =
        lockRows(PAGE, filter, now)
            .andIfPresent(SEAT_IN, "seatKeys", filter.seatKeys(), keys -> keys.toArray(Long[]::new))
            .seek(KEYSET, decode(after), limit);
    return page(run(select), limit)
        .map(
            row ->
                new LockRow(
                    idOf(row, "attempt_id"),
                    takerOf(row),
                    idOf(row, "round_id"),
                    row.get("round_name", String.class),
                    idOf(row, "owner_id"),
                    instantOf(row, "started_at"),
                    instantOf(row, "deadline_at"),
                    row.get("recovery_granted_at") != null));
  }

  @Override
  public Set<Taker> eventPeople(final DeviceMonitorFilter filter) {
    return people(eventRows(PEOPLE, filter));
  }

  @Override
  public Set<Taker> lockPeople(final DeviceMonitorFilter filter, final Instant now) {
    return people(lockRows(PEOPLE, filter, now));
  }

  @Override
  public Map<Long, List<Long>> classIdsOf(final Collection<Long> roundIds) {
    final Map<Long, List<Long>> classes = new LinkedHashMap<>();
    if (roundIds.isEmpty()) {
      return classes;
    }
    final Query query = entityManager.createNativeQuery(CLASSES, Tuple.class);
    query.setParameter("roundIds", roundIds.toArray(Long[]::new));
    for (final Object found : query.getResultList()) {
      final Tuple row = (Tuple) found;
      classes
          .computeIfAbsent(idOf(row, "round_id"), id -> new ArrayList<>())
          .add(idOf(row, "class_id"));
    }
    return classes;
  }

  private static FilteredSelect eventRows(final String outer, final DeviceMonitorFilter filter) {
    return scoped(FilteredSelect.from(outer.formatted(EVENTS)), filter);
  }

  private static FilteredSelect lockRows(
      final String outer, final DeviceMonitorFilter filter, final Instant now) {
    return scoped(
        FilteredSelect.from(outer.formatted(LOCKS))
            .bind("overdueBefore", now.minus(ExamAttempt.GRACE)),
        filter);
  }

  private static FilteredSelect scoped(
      final FilteredSelect select, final DeviceMonitorFilter filter) {
    return select
        .andIfPresent(OWNED_BY, "ownerId", filter.ownerId(), id -> id)
        .andIfPresent(OF_ROUND, "roundId", filter.roundId(), id -> id)
        .andIfPresent(
            ROUND_NAMED,
            "roundName",
            filter.roundName() == null ? null : JdbcSupport.containsPattern(filter.roundName()));
  }

  private Set<Taker> people(final FilteredSelect select) {
    final Set<Taker> people = new LinkedHashSet<>();
    run(select).forEach(row -> people.add(takerOf(row)));
    return people;
  }

  private Cursor decode(final String after) {
    return after == null ? null : cursors.decode(after);
  }

  private CursorPage<Tuple> page(final List<Tuple> rows, final int limit) {
    return KEYSET.page(
        rows, limit, row -> List.of(instantOf(row, "created_at"), idOf(row, "id")), cursors);
  }

  private List<Tuple> run(final FilteredSelect select) {
    final Query query = entityManager.createNativeQuery(select.sql(), Tuple.class);
    select.parameters().forEach(query::setParameter);
    final List<Tuple> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((Tuple) row);
    }
    return rows;
  }

  private static Taker takerOf(final Tuple row) {
    return new Taker(idOf(row, "student_id"), idOf(row, "guest_id"));
  }

  private static Long idOf(final Tuple row, final String column) {
    final Number value = row.get(column, Number.class);
    return value == null ? null : value.longValue();
  }

  private static Instant instantOf(final Tuple row, final String column) {
    final Object value = row.get(column);
    return value instanceof OffsetDateTime offset ? offset.toInstant() : (Instant) value;
  }
}
