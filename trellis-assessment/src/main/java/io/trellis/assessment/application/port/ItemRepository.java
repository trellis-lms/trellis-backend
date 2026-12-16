package io.trellis.assessment.application.port;

import io.trellis.assessment.domain.model.Item;
import java.util.List;
import java.util.Optional;

/**
 * Port to the {@code item_set_item} table. Implementations run inside the caller's transaction and
 * never open one.
 */
public interface ItemRepository {
  Optional<Item> findById(Long itemSetId, Long itemId);

  /** Every item of the set in order, in one query. */
  List<Item> findAllByItemSet(Long itemSetId);

  int countByItemSet(Long itemSetId);

  /** The position after the last item of the set. */
  int positionAfterLastItem(Long itemSetId);

  Item create(Item.Draft draft);

  /**
   * Writes {@code next} if the stored row still has {@code next.version() - 1}.
   *
   * @throws io.trellis.common.error.ConcurrentModificationException when another writer won the
   *     race
   */
  void update(Item next);

  /**
   * @throws io.trellis.common.error.ConcurrentModificationException when the item changed or went
   *     away since it was read
   */
  void delete(Long itemSetId, Long itemId, long expectedVersion);

  /** Removes every item of a set that is being deleted. */
  void deleteAllByItemSet(Long itemSetId);

  /** Gives the items positions 1..n in the order of {@code orderedItemIds}, in one statement. */
  void reorder(Long itemSetId, List<Long> orderedItemIds);
}
