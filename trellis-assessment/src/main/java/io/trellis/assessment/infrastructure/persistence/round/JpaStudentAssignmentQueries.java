package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.api.AssignmentPlace;
import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.assessment.api.dto.AssignmentKind;
import io.trellis.assessment.application.round.port.HandInPlace;
import io.trellis.assessment.application.round.port.StudentAssignmentQueries;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.hibernate.query.NativeQuery;
import org.springframework.stereotype.Repository;

/** Native SQL over {@link StudentAssignmentStatement}. */
@Repository
@RequiredArgsConstructor
class JpaStudentAssignmentQueries implements StudentAssignmentQueries {
  private static final KeysetQuery SOONEST_FIRST =
      KeysetQuery.ascending(
          SortKey.of("planned_at", KeyType.TIMESTAMP),
          SortKey.of("kind", KeyType.STRING),
          SortKey.of("id", KeyType.LONG));
  private static final String PLACES =
      StudentAssignmentStatement.LINES + "SELECT l.id, l.planned_at FROM lines l WHERE TRUE";
  private static final String COUNTS =
      StudentAssignmentStatement.LINES
          + "SELECT l.assignment_group, count(*) AS total FROM lines l GROUP BY l.assignment_group";
  private static final String HAND_INS =
      StudentAssignmentStatement.HAND_INS
          + "SELECT h.id, h.handed_in_at FROM hand_ins h WHERE TRUE";
  private static final String HANDED_IN_ROUNDS =
      StudentAssignmentStatement.HAND_INS + "SELECT h.id FROM hand_ins h";
  private static final KeysetQuery NEWEST_HAND_IN_FIRST =
      KeysetQuery.descending(
          SortKey.of("handed_in_at", KeyType.TIMESTAMP), SortKey.of("id", KeyType.LONG));
  private static final String HANDED_IN_COLUMN = "handed_in_at";
  private static final String GROUP_IS = "l.assignment_group = :group";
  private static final String ID_COLUMN = "id";
  private static final String PLANNED_COLUMN = "planned_at";
  private static final String GROUP_COLUMN = "assignment_group";
  private static final String TOTAL_COLUMN = "total";

  @PersistenceContext private EntityManager entityManager;

  private final CursorCodec cursors;

  @Override
  public List<AssignmentPlace> places(
      final Scope scope,
      final AssignmentGroup group,
      final AssignmentPlace after,
      final int limit) {
    final Cursor cursor =
        after == null
            ? null
            : Cursor.of(
                after.plannedAt().toString(), after.kind().name(), String.valueOf(after.id()));
    final FilteredSelect select =
        bind(FilteredSelect.from(PLACES), scope)
            .bind("unplanned", AssignmentPlace.UNPLANNED.toString())
            .andIfPresent(GROUP_IS, "group", group, Enum::name)
            .seek(SOONEST_FIRST, cursor, limit);
    final NativeQuery<?> query =
        entityManager
            .createNativeQuery(select.sql())
            .unwrap(NativeQuery.class)
            .addScalar(ID_COLUMN, Long.class)
            .addScalar(PLANNED_COLUMN, Instant.class);
    select.parameters().forEach(query::setParameter);

    final List<AssignmentPlace> places = new ArrayList<>();
    for (final Object result : query.getResultList()) {
      final Object[] columns = (Object[]) result;
      places.add(new AssignmentPlace((Instant) columns[1], AssignmentKind.EXAM, (Long) columns[0]));
    }
    return places;
  }

  @Override
  public Map<AssignmentGroup, Long> counts(final Scope scope) {
    final FilteredSelect select =
        bind(FilteredSelect.from(COUNTS), scope)
            .bind("unplanned", AssignmentPlace.UNPLANNED.toString());
    final Query query = entityManager.createNativeQuery(select.sql(), Tuple.class);
    select.parameters().forEach(query::setParameter);

    final Map<AssignmentGroup, Long> counts = new EnumMap<>(AssignmentGroup.class);
    for (final Object result : query.getResultList()) {
      final Tuple row = (Tuple) result;
      counts.put(
          AssignmentGroup.valueOf(row.get(GROUP_COLUMN, String.class)),
          row.get(TOTAL_COLUMN, Number.class).longValue());
    }
    return counts;
  }

  @Override
  public CursorPage<HandInPlace> handIns(final Scope scope, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        bindHandIns(FilteredSelect.from(HAND_INS), scope).seek(NEWEST_HAND_IN_FIRST, cursor, limit);
    final NativeQuery<?> query =
        entityManager
            .createNativeQuery(select.sql())
            .unwrap(NativeQuery.class)
            .addScalar(ID_COLUMN, Long.class)
            .addScalar(HANDED_IN_COLUMN, Instant.class);
    select.parameters().forEach(query::setParameter);

    final List<HandInPlace> places = new ArrayList<>();
    for (final Object result : query.getResultList()) {
      final Object[] columns = (Object[]) result;
      places.add(new HandInPlace((Instant) columns[1], (Long) columns[0]));
    }
    return NEWEST_HAND_IN_FIRST.page(
        places, limit, place -> List.of(place.handedInAt(), place.roundId()), cursors);
  }

  @Override
  public List<Long> handedInRoundIds(final Scope scope) {
    final FilteredSelect select = bindHandIns(FilteredSelect.from(HANDED_IN_ROUNDS), scope);
    final NativeQuery<?> query =
        entityManager
            .createNativeQuery(select.sql())
            .unwrap(NativeQuery.class)
            .addScalar(ID_COLUMN, Long.class);
    select.parameters().forEach(query::setParameter);

    final List<Long> ids = new ArrayList<>();
    for (final Object id : query.getResultList()) {
      ids.add((Long) id);
    }
    return ids;
  }

  private static FilteredSelect bindHandIns(final FilteredSelect select, final Scope scope) {
    return select
        .bind("studentId", scope.studentId())
        .bind("overdueBefore", scope.now().minus(ExamAttempt.GRACE));
  }

  private static FilteredSelect bind(final FilteredSelect select, final Scope scope) {
    final List<Map.Entry<Long, Instant>> classes = List.copyOf(scope.joinedAt().entrySet());
    return bindHandIns(select, scope)
        .bind("classIds", classes.stream().map(Map.Entry::getKey).toArray(Long[]::new))
        .bind(
            "joinedAt",
            classes.stream().map(entry -> entry.getValue().toString()).toArray(String[]::new))
        .bind("teacherIds", scope.teacherIds().toArray(Long[]::new))
        .bind("now", scope.now());
  }
}
