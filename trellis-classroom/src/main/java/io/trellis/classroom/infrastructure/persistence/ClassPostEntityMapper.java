package io.trellis.classroom.infrastructure.persistence;

import io.trellis.classroom.application.classpost.view.ClassPostView;
import io.trellis.classroom.application.classpost.view.PublishedPostRecord;
import io.trellis.classroom.domain.classpost.model.ClassPost;

final class ClassPostEntityMapper {
  private ClassPostEntityMapper() {}

  static ClassPost toDomain(final ClassPostEntity entity) {
    return new ClassPost(
        entity.getId(),
        entity.getClassId(),
        entity.getAuthorId(),
        entity.getTitle(),
        entity.getBody(),
        entity.getState(),
        entity.getPinnedAt(),
        entity.getPublishedAt(),
        entity.getEditedAt(),
        entity.getVersion(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  static ClassPostView toClassPostView(final ClassPostEntity entity) {
    return new ClassPostView(
        entity.getId().toString(),
        entity.getClassId().toString(),
        entity.getTitle(),
        entity.getBody(),
        entity.getState(),
        entity.getPinnedAt() != null,
        entity.getPublishedAt(),
        entity.getEditedAt(),
        entity.getCreatedAt(),
        entity.getUpdatedAt(),
        entity.getVersion());
  }

  static PublishedPostRecord toPublishedPostRecord(final ClassPostEntity entity) {
    return new PublishedPostRecord(
        entity.getId(),
        entity.getClassId(),
        entity.getAuthorId(),
        entity.getTitle(),
        entity.getBody(),
        entity.getPinnedAt() != null,
        entity.getPublishedAt(),
        entity.getEditedAt());
  }
}
