package io.trellis.assessment.web.rest.dto.authoring;

import io.trellis.assessment.domain.model.ItemSetDescription;
import jakarta.validation.constraints.NotNull;

/**
 * Body of create and update. Bean Validation checks shape only (present, right type); the business
 * limits are enforced by {@code ItemSetDescriptionValidator} for every caller.
 */
public record ItemSetRequest(@NotNull String title, String description, String tag) {
  public ItemSetDescription toDetails() {
    return new ItemSetDescription(title, description, tag);
  }
}
