package io.trellis.assessment.infrastructure.persistence.item;

import io.trellis.assessment.application.port.ItemRepository;
import io.trellis.assessment.domain.model.Item;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Implements the item port: native statements on {@link ItemJpaRepository} (ADR 0004). */
@Repository
@RequiredArgsConstructor
class JpaItemRepository implements ItemRepository {

  private final ItemJpaRepository items;
  private final ItemEntityMapper mapper;

  @Override
  public Optional<Item> findById(final Long itemSetId, final Long itemId) {
    return items.findInSet(itemSetId, itemId).map(mapper::toDomain);
  }

  @Override
  public List<Item> findAllByItemSet(final Long itemSetId) {
    return items.findAllInSet(itemSetId).stream().map(mapper::toDomain).toList();
  }

  @Override
  public int countByItemSet(final Long itemSetId) {
    return items.countInSet(itemSetId);
  }

  @Override
  public int positionAfterLastItem(final Long itemSetId) {
    return items.positionAfterLastItem(itemSetId);
  }

  @Override
  public Item create(final Item.Draft draft) {
    return mapper.toDomain(items.save(mapper.toNewRow(draft)));
  }

  @Override
  public void update(final Item next) {
    final ItemEntity parameters = new ItemEntity();
    mapper.copyDefinitionTo(parameters, next.details());

    final int rows =
        items.updateIfVersionMatches(
            next.id(),
            next.itemSetId(),
            parameters.getType().name(),
            parameters.getPrompt(),
            parameters.getContent(),
            parameters.getAnswerKey(),
            parameters.getExplanation(),
            parameters.getMediaAnchorVideoId(),
            parameters.getMediaAnchorStartMs(),
            parameters.getMediaAnchorEndMs(),
            next.version(),
            next.updatedAt(),
            next.version() - 1);
    JdbcSupport.requireUpdated(rows, Item.AGGREGATE_TYPE, next.id());
  }

  @Override
  public void delete(final Long itemSetId, final Long itemId, final long expectedVersion) {
    final int rows = items.deleteIfVersionMatches(itemId, itemSetId, expectedVersion);
    JdbcSupport.requireUpdated(rows, Item.AGGREGATE_TYPE, itemId);
  }

  @Override
  public void deleteAllByItemSet(final Long itemSetId) {
    items.deleteAllInSet(itemSetId);
  }

  @Override
  public void reorder(final Long itemSetId, final List<Long> orderedItemIds) {
    items.reorder(itemSetId, orderedItemIds.toArray(Long[]::new));
  }
}
