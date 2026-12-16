package io.trellis.assessment.application.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.port.ItemRepository;
import io.trellis.assessment.application.port.ItemSetRepository;
import io.trellis.assessment.domain.model.Item;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Loads an item set the caller owns, or reports it missing.
 *
 * <p>A collaborator, not a use case: every read and write starts here, and they must agree on what
 * "not found" means. Another user's set, a set that does not exist and an id that is not even a
 * number all answer the same 404, so the error cannot be used to find out which sets exist. When
 * sharing arrives (grants on the {@code item-set} scope) this is the one place that changes.
 */
@Service
@RequiredArgsConstructor
public class ItemSetLoader {

  private final ItemSetRepository itemSetRepository;
  private final ItemRepository itemRepository;

  public ItemSet requireOwnedItemSet(final RequestContext ctx, final String id) {
    final ItemSet itemSet =
        itemSetRepository
            .findById(parseOrNotFound(id))
            .orElseThrow(() -> AssessmentErrors.itemSetNotFound(id));
    final Long callerId = ActorIds.userIdOf(ctx.actor()).orElse(null);
    if (!itemSet.isOwnedBy(callerId)) {
      throw AssessmentErrors.itemSetNotFound(id);
    }
    return itemSet;
  }

  public Item requireItemOf(final ItemSet itemSet, final String itemId) {
    final String setId = itemSet.id().toString();
    final Long parsedItemId = parseItemOrNotFound(setId, itemId);
    return itemRepository
        .findById(itemSet.id(), parsedItemId)
        .orElseThrow(() -> AssessmentErrors.itemNotFound(setId, itemId));
  }

  private static Long parseOrNotFound(final String id) {
    try {
      return EntityIds.parse(id);
    } catch (IllegalArgumentException malformed) {
      throw AssessmentErrors.itemSetNotFound(id);
    }
  }

  private static Long parseItemOrNotFound(final String setId, final String itemId) {
    try {
      return EntityIds.parse(itemId);
    } catch (IllegalArgumentException malformed) {
      throw AssessmentErrors.itemNotFound(setId, itemId);
    }
  }
}
