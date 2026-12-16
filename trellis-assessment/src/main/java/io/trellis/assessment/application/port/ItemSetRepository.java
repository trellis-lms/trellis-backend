package io.trellis.assessment.application.port;

import io.trellis.assessment.domain.model.ItemSet;
import java.util.Optional;

/**
 * Port to the {@code item_set} table. Implementations run inside the caller's transaction and never
 * open one.
 */
public interface ItemSetRepository {
  boolean existsById(Long id);

  Optional<ItemSet> findById(Long id);

  ItemSet create(ItemSet.Draft draft);

  /**
   * Writes the details of {@code next} if the stored row still has {@code next.version() - 1}.
   *
   * @throws io.trellis.common.error.ConcurrentModificationException when another writer won the
   *     race
   */
  void update(ItemSet next);

  /**
   * Like {@link #update} but writes only the version and the time: the items changed, not the set.
   */
  void recordItemsChanged(ItemSet next);

  /**
   * Removes the set and every item of it, if the stored row still has {@code expectedVersion}.
   *
   * @throws io.trellis.common.error.ConcurrentModificationException when another writer won the
   *     race
   */
  void delete(Long id, long expectedVersion);
}
