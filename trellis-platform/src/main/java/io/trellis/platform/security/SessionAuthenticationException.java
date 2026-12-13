package io.trellis.platform.security;

import io.trellis.common.context.Actor;
import io.trellis.common.error.ErrorCode;
import java.util.Objects;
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
    this.errorCode = Objects.requireNonNull(errorCode, "errorCode");
    this.actor = Objects.requireNonNull(actor, "actor");
  }

  public ErrorCode errorCode() {
    return errorCode;
  }

  public Actor actor() {
    return actor;
  }
}
