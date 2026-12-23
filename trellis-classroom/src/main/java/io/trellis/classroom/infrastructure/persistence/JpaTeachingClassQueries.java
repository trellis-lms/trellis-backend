package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.application.teachingclass.port.ClassFilter;
import io.trellis.classroom.application.teachingclass.port.TeachingClassQueries;
import io.trellis.classroom.application.teachingclass.view.ClassCounts;
import io.trellis.classroom.application.teachingclass.view.ClassListItemView;
import io.trellis.classroom.application.teachingclass.view.ClassTotalsView;
import io.trellis.classroom.domain.teachingclass.model.InviteState;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** The keyset page of a teacher's classes, then the counts of that page in one further query. */
@Repository
@RequiredArgsConstructor
class JpaTeachingClassQueries implements TeachingClassQueries {
  private static final KeysetQuery KEYSET = KeysetQuery.descending(SortKey.of("id", KeyType.LONG));
  private static final String SELECT = "SELECT c.* FROM teaching_class c WHERE TRUE";
  private static final String OWNED_BY = "c.owner_id = :ownerId";
  private static final String ACTIVE = "c.archived_at IS NULL";
  private static final String ARCHIVED = "c.archived_at IS NOT NULL";
  private static final String NAME_CONTAINS = "c.name ILIKE :name ESCAPE '\\'";

  @PersistenceContext private EntityManager entityManager;
  private final CursorCodec cursors;
  private final TeachingClassJpaRepository classes;

  @Override
  public CursorPage<ClassListItemView> pageOwnedBy(
      final Long ownerId,
      final ClassFilter filter,
      final String after,
      final int limit,
      final Instant now) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(SELECT)
            .and(OWNED_BY)
            .bind("ownerId", ownerId)
            .and(filter.archived() ? ARCHIVED : ACTIVE)
            .andIfPresent(
                NAME_CONTAINS,
                "name",
                filter.query() == null ? null : JdbcSupport.containsPattern(filter.query()))
            .seek(KEYSET, cursor, limit);

    final Query query = entityManager.createNativeQuery(select.sql(), TeachingClassEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<TeachingClassEntity> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((TeachingClassEntity) row);
    }

    final CursorPage<TeachingClassEntity> page =
        KEYSET.page(rows, limit, row -> List.of(row.getId()), cursors);
    final Map<Long, ClassCounts> counts =
        countsOf(page.items().stream().map(TeachingClassEntity::getId).toList(), now);
    return page.map(
        row ->
            TeachingClassEntityMapper.toListItemView(
                row, counts.getOrDefault(row.getId(), ClassCounts.NONE)));
  }

  @Override
  public ClassTotalsView totalsOf(final Long ownerId, final Instant now) {
    final TeachingClassJpaRepository.ClassTotalsRow row =
        classes.totalsOf(ownerId, InviteState.PENDING.name(), now);
    return new ClassTotalsView(row.getActiveClasses(), row.getStudents(), row.getOpenInvites());
  }

  @Override
  public Map<Long, ClassCounts> countsOf(final Collection<Long> classIds, final Instant now) {
    if (classIds.isEmpty()) {
      return Map.of();
    }
    return classes.countsOf(classIds.toArray(Long[]::new), InviteState.PENDING.name(), now).stream()
        .collect(
            Collectors.toMap(
                TeachingClassJpaRepository.ClassCountRow::getClassId,
                row -> new ClassCounts(row.getStudents(), row.getOpenInvites()),
                (first, second) -> first));
  }
}
