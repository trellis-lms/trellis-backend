package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.assessment.api.AssignmentPlace;
import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.assessment.api.dto.AssignmentKind;
import io.trellis.common.page.Cursor;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentToDoQueries;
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
import org.hibernate.query.NativeQuery;
import org.springframework.stereotype.Repository;

/** Native SQL; the classes of the student come in as arrays, because classroom owns them. */
@Repository
class JpaVideoAssignmentToDoQueries implements VideoAssignmentToDoQueries {
  private static final KeysetQuery SOONEST_FIRST =
      KeysetQuery.ascending(
          SortKey.of("planned_at", KeyType.TIMESTAMP),
          SortKey.of("kind", KeyType.STRING),
          SortKey.of("id", KeyType.LONG));
  /*
   * Java twin: AssignmentRosters (who has the lesson) and VideoAssignmentFeed.toItem (the status its
   * group follows from). Change them together; VideoListRulesTest compares the two.
   */
  private static final String LINES =
      """
      WITH lines AS (
        SELECT a.id, 'VIDEO' AS kind, a.due_at AS planned_at,
               CASE WHEN p.completed_at IS NOT NULL
                         AND (a.quiz_round_id IS NULL
                              OR a.quiz_round_id = ANY(CAST(:handedIn AS bigint[])))
                      THEN 'DONE'
                    WHEN p.completed_at IS NOT NULL
                         AND a.quiz_round_id = ANY(CAST(:missed AS bigint[])) THEN 'DONE'
                    WHEN NOT EXISTS (SELECT 1 FROM video_assignment_class c
                                      WHERE c.assignment_id = a.id
                                        AND c.class_id = ANY(CAST(:openClassIds AS bigint[])))
                      THEN 'DONE'
                    WHEN a.opens_at > :now THEN 'UPCOMING'
                    ELSE 'TO_DO' END AS assignment_group,
               p.completed_at IS NOT NULL
                 AND (a.quiz_round_id IS NULL
                      OR a.quiz_round_id = ANY(CAST(:handedIn AS bigint[]))) AS finished
          FROM video_assignment a
          LEFT JOIN video_assignment_progress p
            ON p.assignment_id = a.id AND p.student_id = :studentId
         WHERE a.cancelled_at IS NULL
           AND EXISTS (SELECT 1 FROM video_assignment_class c
                         JOIN unnest(CAST(:classIds AS bigint[]),
                                     CAST(CAST(:joinedAt AS text[]) AS timestamptz[]))
                                AS j(class_id, joined_at)
                           ON j.class_id = c.class_id
                        WHERE c.assignment_id = a.id
                          AND (p.id IS NOT NULL OR j.joined_at <= a.due_at)))
      """;
  private static final String PLACES = LINES + "SELECT l.id, l.planned_at FROM lines l WHERE TRUE";
  private static final String COUNTS =
      LINES
          + "SELECT l.assignment_group, count(*) AS total FROM lines l GROUP BY l.assignment_group";
  private static final String COMPLETED = LINES + "SELECT count(*) FROM lines l WHERE l.finished";
  private static final String EXAMS_OF_COMPLETED =
      """
      SELECT DISTINCT a.quiz_round_id
        FROM video_assignment_progress p
        JOIN video_assignment a ON a.id = p.assignment_id
       WHERE p.student_id = :studentId AND p.completed_at IS NOT NULL
         AND a.quiz_round_id IS NOT NULL
      """;
  private static final String GROUP_IS = "l.assignment_group = :group";
  private static final String ID_COLUMN = "id";
  private static final String PLANNED_COLUMN = "planned_at";
  private static final String GROUP_COLUMN = "assignment_group";
  private static final String TOTAL_COLUMN = "total";

  @PersistenceContext private EntityManager entityManager;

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
      places.add(
          new AssignmentPlace((Instant) columns[1], AssignmentKind.VIDEO, (Long) columns[0]));
    }
    return places;
  }

  @Override
  public Map<AssignmentGroup, Long> counts(final Scope scope) {
    final FilteredSelect select = bind(FilteredSelect.from(COUNTS), scope);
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
  public long completedCount(final Scope scope) {
    final FilteredSelect select = bind(FilteredSelect.from(COMPLETED), scope);
    final Query query = entityManager.createNativeQuery(select.sql(), Long.class);
    select.parameters().forEach(query::setParameter);
    return (Long) query.getSingleResult();
  }

  @Override
  public List<Long> examsOfCompleted(final long studentId) {
    final Query query = entityManager.createNativeQuery(EXAMS_OF_COMPLETED, Long.class);
    query.setParameter("studentId", studentId);

    final List<Long> ids = new ArrayList<>();
    for (final Object id : query.getResultList()) {
      ids.add((Long) id);
    }
    return ids;
  }

  private static FilteredSelect bind(final FilteredSelect select, final Scope scope) {
    final List<Map.Entry<Long, Instant>> classes = List.copyOf(scope.joinedAt().entrySet());
    return select
        .bind("studentId", scope.studentId())
        .bind("classIds", classes.stream().map(Map.Entry::getKey).toArray(Long[]::new))
        .bind(
            "joinedAt",
            classes.stream().map(entry -> entry.getValue().toString()).toArray(String[]::new))
        .bind("openClassIds", scope.openClassIds().toArray(Long[]::new))
        .bind("handedIn", scope.handedInRoundIds().toArray(Long[]::new))
        .bind("missed", scope.missedRoundIds().toArray(Long[]::new))
        .bind("now", scope.now());
  }
}
