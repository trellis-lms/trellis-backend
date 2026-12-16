package io.trellis.assessment.infrastructure.persistence.itemset;

import io.trellis.assessment.application.port.ItemRepository;
import io.trellis.assessment.application.port.ItemSetRepository;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Implements the item set write port with native statements on {@link ItemSetJpaRepository} (ADR
 * 0004).
 */
@Repository
@RequiredArgsConstructor
class JpaItemSetRepository implements ItemSetRepository {
  private final ItemSetJpaRepository itemSets;
  private final ItemRepository items;

  @Override
  public boolean existsById(final Long id) {
    return itemSets.existsById(id);
  }

  @Override
  public Optional<ItemSet> findById(final Long id) {
    return itemSets.findById(id).map(ItemSetEntityMapper::toDomain);
  }

  @Override
  public ItemSet create(final ItemSet.Draft draft) {
    return ItemSetEntityMapper.toDomain(itemSets.save(ItemSetEntityMapper.toEntity(draft)));
  }

  @Override
  public void update(final ItemSet next) {
    final int rows =
        itemSets.updateIfVersionMatches(
            next.id(),
            next.details().title(),
            next.details().description(),
            next.details().tag(),
            next.version(),
            next.updatedAt(),
            next.version() - 1);
    JdbcSupport.requireUpdated(rows, ItemSet.AGGREGATE_TYPE, next.id());
  }

  @Override
  public void recordItemsChanged(final ItemSet next) {
    final int rows =
        itemSets.recordItemsChangedIfVersionMatches(
            next.id(), next.version(), next.updatedAt(), next.version() - 1);
    JdbcSupport.requireUpdated(rows, ItemSet.AGGREGATE_TYPE, next.id());
  }

  @Override
  public void delete(final Long id, final long expectedVersion) {
    // The set goes first so a writer that changed it meanwhile aborts before any item is lost; the
    // transaction rolls the rest back if the guarded delete then finds nothing.
    final int rows = itemSets.deleteIfVersionMatches(id, expectedVersion);
    JdbcSupport.requireUpdated(rows, ItemSet.AGGREGATE_TYPE, id);
    items.deleteAllByItemSet(id);
  }
}
