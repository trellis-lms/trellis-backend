package io.trellis.app.platform.domain.maintenance;

import io.trellis.app.error.AppMessages;
import io.trellis.common.error.ValidationException;
import io.trellis.common.validation.Violation;
import java.util.List;

/**
 * What an administrator wants visitors to read during maintenance. Framework-free; the one rule is
 * that the visitor page is empty without a message, so switching the mode on needs one. Text is
 * trimmed here, once, so storage and the response agree.
 */
public record MaintenanceSetting(boolean enabled, String title, String message) {
  public static final String CODE_REQUIRED = "REQUIRED";

  public static MaintenanceSetting of(
      final boolean enabled, final String title, final String message) {
    final String trimmedMessage = message.trim();
    if (enabled && trimmedMessage.isEmpty()) {
      throw new ValidationException(
          List.of(
              new Violation(
                  AppMessages.Fields.MESSAGE,
                  CODE_REQUIRED,
                  AppMessages.MAINTENANCE_MESSAGE_REQUIRED.formatted(AppMessages.Fields.MESSAGE))));
    }
    return new MaintenanceSetting(enabled, title.trim(), trimmedMessage);
  }
}
