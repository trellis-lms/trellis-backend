package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.application.teachingclass.view.ClassCounts;
import io.trellis.classroom.application.teachingclass.view.ClassListItemView;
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
}
