package io.trellis.assessment.application.validation;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentMessages.Fields;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.domain.model.ItemSetDescription;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import org.springframework.stereotype.Component;

/**
 * Business rules of item set details, shared by create and update. Bean Validation on the request
 * only checks shape; these rules are the contract. Every rule reports a violation instead of
 * throwing, so the caller gets all of them at once.
 */
@Component
public class ItemSetDescriptionValidator implements CommandValidator<ItemSetDescription> {

  @Override
  public void validate(
      final RequestContext ctx, final ItemSetDescription details, final Violations violations) {
    final String title = details.title();
    violations.check(
        title != null && !title.isBlank(),
        Fields.TITLE,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.FIELD_REQUIRED.formatted(Fields.TITLE));
    if (title != null) {
      violations.check(
          title.length() <= ItemSetDescription.TITLE_MAX,
          Fields.TITLE,
          AssessmentViolationCodes.TOO_LONG,
          AssessmentMessages.FIELD_TOO_LONG.formatted(Fields.TITLE, ItemSetDescription.TITLE_MAX));
      // A title ends up in list rows and event payloads; line breaks there break layouts.
      violations.check(
          title.chars().noneMatch(Character::isISOControl),
          Fields.TITLE,
          AssessmentViolationCodes.CONTROL_CHARACTERS,
          AssessmentMessages.FIELD_SINGLE_LINE.formatted(Fields.TITLE));
    }

    final String description = details.description();
    if (description != null) {
      violations.check(
          description.length() <= ItemSetDescription.DESCRIPTION_MAX,
          Fields.DESCRIPTION,
          AssessmentViolationCodes.TOO_LONG,
          AssessmentMessages.FIELD_TOO_LONG.formatted(
              Fields.DESCRIPTION, ItemSetDescription.DESCRIPTION_MAX));
    }

    final String tag = details.tag();
    if (tag != null) {
      violations.check(
          tag.length() <= ItemSetDescription.TAG_MAX,
          Fields.TAG,
          AssessmentViolationCodes.TOO_LONG,
          AssessmentMessages.FIELD_TOO_LONG.formatted(Fields.TAG, ItemSetDescription.TAG_MAX));
      violations.check(
          tag.chars().noneMatch(Character::isISOControl),
          Fields.TAG,
          AssessmentViolationCodes.CONTROL_CHARACTERS,
          AssessmentMessages.FIELD_SINGLE_LINE.formatted(Fields.TAG));
    }
  }
}
