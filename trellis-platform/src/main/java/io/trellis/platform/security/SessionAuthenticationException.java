package io.trellis.platform.security;

import io.trellis.common.context.Actor;
import io.trellis.common.error.ErrorCode;
import io.trellis.common.validation.Checks;
import io.trellis.platform.error.PlatformMessages;
import org.springframework.security.authentication.AccountStatusException;

/**
 * Terminal bearer authentication rejection carrying the Trellis {@link ErrorCode} and resolved
 * account {@link Actor} so the HTTP security edge emits the specific 401 code and records the
 * account in {@code security_event}.
 */
public final class SessionAuthenticationException extends AccountStatusException {
  private static final long serialVersionUID = 1L;

  private final transient ErrorCode errorCode;
  private final transient Actor actor;

  public SessionAuthenticationException(
      final ErrorCode errorCode, final Actor actor, final String detail) {
    super(detail);
    this.errorCode = Checks.notNull(errorCode, PlatformMessages.Fields.ERROR_CODE);
    this.actor = Checks.notNull(actor, PlatformMessages.Fields.ACTOR);
  }

  public ErrorCode errorCode() {
    return errorCode;
  }

  public Actor actor() {
    return actor;
  }
}
