package io.trellis.identity.infrastructure.security;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.application.support.ExternalPrincipalRejectedException;
import io.trellis.identity.application.usecase.principal.ResolveExternalPrincipalUseCase;
import io.trellis.platform.error.PlatformMessages;
import io.trellis.platform.security.ExternalPrincipal;
import io.trellis.platform.security.ExternalPrincipalResolver;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;

/** Plugs identity into the platform's token authentication (ADR 0013). */
@Component
@RequiredArgsConstructor
final class ExternalPrincipalResolverAdapter implements ExternalPrincipalResolver {
  private static final String COMPONENT = "identity.external-principal";

  private final ResolveExternalPrincipalUseCase resolveExternalPrincipal;
  private final Clock clock;

  @Override
  public Long resolve(final ExternalPrincipal principal) {
    // Authentication precedes any request context, so the audit entry is attributed to the
    // component.
    final RequestContext ctx = RequestContext.system(COMPONENT, clock);

    try {
      return resolveExternalPrincipal.execute(ctx, principal);
    } catch (final ExternalPrincipalRejectedException rejected) {
      throw new BadCredentialsException(PlatformMessages.IDENTITY_CLAIMS_INVALID, rejected);
    }
  }
}
