package io.trellis.assessment.application.validation;

import io.trellis.assessment.domain.model.SubmittedItem;
import io.trellis.assessment.domain.policy.SubmittedItemRules;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import org.springframework.stereotype.Component;

/** Runs the per-type rules of an item for add and update, so both accept exactly the same items. */
@Component
public class SubmittedItemValidator implements CommandValidator<SubmittedItem> {

  @Override
  public void validate(
      final RequestContext ctx, final SubmittedItem input, final Violations violations) {
    SubmittedItemRules.collectViolations(input, violations);
  }
}
