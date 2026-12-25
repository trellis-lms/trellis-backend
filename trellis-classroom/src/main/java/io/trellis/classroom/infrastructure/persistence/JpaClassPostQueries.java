package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.api.dto.ClassPostState;
import io.trellis.classroom.application.classpost.port.ClassPostQueries;
import io.trellis.classroom.application.classpost.view.ClassPostView;
import io.trellis.classroom.application.classpost.view.PublishedPostRecord;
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
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Both lists walk the index {@code ix_class_post_list}. */
@Repository
@RequiredArgsConstructor
class JpaClassPostQueries implements ClassPostQueries {
  private static final KeysetQuery KEYSET =
      KeysetQuery.descending(
          SortKey.of("pin_order", KeyType.TIMESTAMP),
          SortKey.of("listed_at", KeyType.TIMESTAMP),
          SortKey.of("id", KeyType.LONG));
  private static final String SELECT = "SELECT p.* FROM class_post p WHERE TRUE";
  private static final String OF_CLASS = "p.class_id = :classId";
  private static final String IN_STATE = "p.state = :state";

  @PersistenceContext private EntityManager entityManager;
  private final CursorCodec cursors;

  @Override
  public CursorPage<ClassPostView> pageOf(
      final Long classId, final ClassPostState state, final String after, final int limit) {
    return page(classId, state, after, limit).map(ClassPostEntityMapper::toClassPostView);
  }

  @Override
  public CursorPage<PublishedPostRecord> publishedPageOf(
      final Long classId, final String after, final int limit) {
    return page(classId, ClassPostState.PUBLISHED, after, limit)
        .map(ClassPostEntityMapper::toPublishedPostRecord);
  }

  private CursorPage<ClassPostEntity> page(
      final Long classId, final ClassPostState state, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(SELECT)
            .and(OF_CLASS)
            .bind("classId", classId)
            .andIfPresent(IN_STATE, "state", state, ClassPostState::name)
            .seek(KEYSET, cursor, limit);

    final Query query = entityManager.createNativeQuery(select.sql(), ClassPostEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<ClassPostEntity> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((ClassPostEntity) row);
    }
    return KEYSET.page(
        rows, limit, row -> List.of(row.getPinOrder(), row.getListedAt(), row.getId()), cursors);
  }
}
