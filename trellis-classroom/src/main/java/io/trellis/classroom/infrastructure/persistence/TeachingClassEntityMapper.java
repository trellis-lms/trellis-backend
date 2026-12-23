package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.application.teachingclass.view.ClassCounts;
import io.trellis.classroom.application.teachingclass.view.ClassListItemView;
import io.trellis.classroom.application.teachingclass.view.MemberRecord;
import io.trellis.classroom.application.teachingclass.view.MyClassRecord;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.classroom.domain.teachingclass.value.InviteCode;

final class TeachingClassEntityMapper {
  private TeachingClassEntityMapper() {}

  static TeachingClass toDomain(final TeachingClassEntity entity) {
    return new TeachingClass(
        entity.getId(),
        entity.getOwnerId(),
        entity.getName(),
        entity.getDescription(),
        entity.getArchivedAt(),
        entity.getVersion(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  static ClassInvite toDomain(final TeachingClassInviteEntity entity) {
    return new ClassInvite(
        entity.getId(),
        entity.getClassId(),
        new InviteCode(entity.getCode()),
        entity.getState(),
        entity.getExpiresAt(),
        entity.getCreatedBy(),
        entity.getAcceptedBy(),
        entity.getAcceptedAt(),
        entity.getRevokedAt(),
        entity.getCreatedAt());
  }

  static ClassListItemView toListItemView(
      final TeachingClassEntity entity, final ClassCounts counts) {
    return new ClassListItemView(
        entity.getId().toString(),
        entity.getName(),
        entity.getDescription(),
        entity.getArchivedAt() != null,
        entity.getArchivedAt(),
        entity.getVersion(),
        counts.students(),
        counts.openInvites(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  static MemberRecord toMemberRecord(final TeachingClassMemberEntity entity) {
    return new MemberRecord(entity.getStudentId(), entity.getJoinedAt(), entity.getRemovedAt());
  }

  static MyClassRecord toMyClassRecord(final TeachingClassMemberJpaRepository.MyClassRow row) {
    return new MyClassRecord(
        row.getClassId(),
        row.getName(),
        row.getDescription(),
        row.getOwnerId(),
        Boolean.TRUE.equals(row.getArchived()),
        row.getJoinedAt(),
        row.getStudentCount());
  }

  static ClassMembership toMembership(final TeachingClassMemberEntity entity) {
    return new ClassMembership(entity.getClassId(), entity.getStudentId(), entity.getJoinedAt());
  }

  static ClassHead toHead(final TeachingClassEntity entity) {
    return new ClassHead(
        entity.getId(), entity.getOwnerId(), entity.getName(), entity.getArchivedAt() != null);
  }
}
