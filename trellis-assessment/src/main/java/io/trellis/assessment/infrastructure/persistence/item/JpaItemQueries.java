package io.trellis.assessment.infrastructure.persistence.item;

import io.trellis.assessment.application.mapper.ItemSetMapper;
import io.trellis.assessment.application.port.ItemQueries;
import io.trellis.assessment.application.view.ItemWithAnswerKeyView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** Implements the item read port with the same one query the write side uses (ADR 0004). */
@Repository
@RequiredArgsConstructor
class JpaItemQueries implements ItemQueries {

  private final ItemJpaRepository items;
  private final ItemEntityMapper mapper;

  @Override
  public List<ItemWithAnswerKeyView> itemsWithAnswerKeys(final Long itemSetId) {
    return items.findAllInSet(itemSetId).stream()
        .map(mapper::toDomain)
        .map(ItemSetMapper::toItemWithAnswerKeyView)
        .toList();
  }
}
