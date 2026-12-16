package io.trellis.assessment.infrastructure.persistence.itemset;

import io.trellis.assessment.application.view.ItemSetSummaryView;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.assessment.domain.model.ItemSetDescription;

/** The one place that converts between the immutable item set and its mutable row (ADR 0004). */
final class ItemSetEntityMapper {
  private ItemSetEntityMapper() {}

  static ItemSet toDomain(final ItemSetEntity entity) {
    return new ItemSet(
        entity.getId(),
        new ItemSetDescription(entity.getTitle(), entity.getDescription(), entity.getTag()),
        entity.getOwnerId(),
        entity.getVersion(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  static ItemSetEntity toEntity(final ItemSet.Draft draft) {
    final ItemSetEntity entity = new ItemSetEntity();
    entity.setOwnerId(draft.ownerId());
    entity.setTitle(draft.details().title());
    entity.setDescription(draft.details().description());
    entity.setTag(draft.details().tag());
    entity.setVersion(draft.version());
    entity.setCreatedAt(draft.createdAt());
    entity.setUpdatedAt(draft.updatedAt());
    return entity;
  }

  static ItemSetSummaryView toSummaryView(final ItemSetEntity entity) {
    return new ItemSetSummaryView(
        entity.getId().toString(),
        entity.getTitle(),
        entity.getDescription(),
        entity.getTag(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }
}
