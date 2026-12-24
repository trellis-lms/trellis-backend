package io.trellis.platform.media.api;

import io.trellis.common.validation.Checks;
import io.trellis.platform.media.error.MediaMessages;

/**
 * What uses a picture: a module's own aggregate, named by the module, its type and its id. No
 * foreign key points at it (ADR 0004); the module keeps the references in step with its content.
 */
public record MediaOwner(String module, String type, Long id) {
  public MediaOwner {
    Checks.notBlank(module, MediaMessages.Fields.OWNER_MODULE);
    Checks.notBlank(type, MediaMessages.Fields.OWNER_TYPE);
    Checks.notNull(id, MediaMessages.Fields.OWNER_ID);
  }
}
