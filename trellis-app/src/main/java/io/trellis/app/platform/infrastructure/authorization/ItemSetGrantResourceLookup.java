package io.trellis.app.platform.infrastructure.authorization;

import io.trellis.assessment.api.security.AssessmentScopes;
import io.trellis.assessment.application.port.ItemSetRepository;
import io.trellis.common.id.EntityIds;
import io.trellis.identity.application.port.GrantResourceLookup;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * The {@code item-set} authorization scope names an item set by its numeric id, the same decimal
 * string the API shows. A grant on a set that does not exist is refused as "resource not found".
 */
@Component
@RequiredArgsConstructor
public class ItemSetGrantResourceLookup implements GrantResourceLookup {
  private final ItemSetRepository itemSetRepository;

  @Override
  public String scopeType() {
    return AssessmentScopes.ITEM_SET;
  }

  @Override
  public boolean exists(final String resourceId) {
    final Long itemSetId;
    try {
      itemSetId = EntityIds.parse(resourceId);
    } catch (IllegalArgumentException malformed) {
      return false;
    }
    return itemSetRepository.existsById(itemSetId);
  }
}
