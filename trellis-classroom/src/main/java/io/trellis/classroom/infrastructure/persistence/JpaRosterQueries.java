package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.application.teachingclass.port.RosterQueries;
import io.trellis.classroom.application.teachingclass.view.ClassSeatRecord;
import io.trellis.classroom.application.teachingclass.view.MemberRecord;
import io.trellis.classroom.application.teachingclass.view.MyClassRecord;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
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
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Rosters and codes of one class, and the classes of one student. */
@Repository
@RequiredArgsConstructor
class JpaRosterQueries implements RosterQueries {
  /** Members in the order they joined. */
  private static final KeysetQuery MEMBER_KEYSET =
      KeysetQuery.ascending(SortKey.of("id", KeyType.LONG));

  /** Newest code first. */
  private static final KeysetQuery INVITE_KEYSET =
      KeysetQuery.descending(SortKey.of("id", KeyType.LONG));

  private static final String MEMBERS = "SELECT m.* FROM teaching_class_member m WHERE TRUE";
  private static final String INVITES = "SELECT i.* FROM teaching_class_invite i WHERE TRUE";
  private static final String MEMBER_OF_CLASS = "m.class_id = :classId";
  private static final String MEMBER_ACTIVE = "m.removed_at IS NULL";
  private static final String INVITE_OF_CLASS = "i.class_id = :classId";

  @PersistenceContext private EntityManager entityManager;
  private final CursorCodec cursors;
  private final TeachingClassMemberJpaRepository members;

  @Override
  public CursorPage<MemberRecord> pageMembers(
      final Long classId, final boolean includeRemoved, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(MEMBERS).and(MEMBER_OF_CLASS).bind("classId", classId);
    if (!includeRemoved) {
      select.and(MEMBER_ACTIVE);
    }
    select.seek(MEMBER_KEYSET, cursor, limit);

    final List<TeachingClassMemberEntity> rows = fetch(select, TeachingClassMemberEntity.class);
    return MEMBER_KEYSET
        .page(rows, limit, row -> List.of(row.getId()), cursors)
        .map(TeachingClassEntityMapper::toMemberRecord);
  }

  @Override
  public CursorPage<ClassInvite> pageInvites(
      final Long classId, final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(INVITES)
            .and(INVITE_OF_CLASS)
            .bind("classId", classId)
            .seek(INVITE_KEYSET, cursor, limit);

    final List<TeachingClassInviteEntity> rows = fetch(select, TeachingClassInviteEntity.class);
    return INVITE_KEYSET
        .page(rows, limit, row -> List.of(row.getId()), cursors)
        .map(TeachingClassEntityMapper::toDomain);
  }

  @Override
  public List<MyClassRecord> classesOf(final Long studentId) {
    return members.classesOf(studentId, null).stream()
        .map(TeachingClassEntityMapper::toMyClassRecord)
        .toList();
  }

  @Override
  public Optional<MyClassRecord> classOf(final Long classId, final Long studentId) {
    return members.classesOf(studentId, classId).stream()
        .findFirst()
        .map(TeachingClassEntityMapper::toMyClassRecord);
  }

  @Override
  public List<ClassSeatRecord> activeSeatsOf(final Long classId) {
    return members.activeSeatsOf(classId).stream()
        .map(seat -> new ClassSeatRecord(seat.getMemberId(), seat.getStudentId()))
        .toList();
  }

  private <T> List<T> fetch(final FilteredSelect select, final Class<T> entityType) {
    final Query query = entityManager.createNativeQuery(select.sql(), entityType);
    select.parameters().forEach(query::setParameter);
    final List<T> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add(entityType.cast(row));
    }
    return rows;
  }
}
