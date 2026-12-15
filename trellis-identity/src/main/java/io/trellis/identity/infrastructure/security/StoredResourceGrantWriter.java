package io.trellis.identity.infrastructure.security;

import io.trellis.common.context.RequestContext;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.support.GrantTargetValidator;
import io.trellis.identity.application.support.ResourceRoleRegistry;
import io.trellis.platform.security.authz.GrantSubject;
import io.trellis.platform.security.authz.GrantSubjectType;
import io.trellis.platform.security.authz.ResourceGrantWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Keeps ownership grants atomic with the business resource that created them. */
@Component
@RequiredArgsConstructor
public class StoredResourceGrantWriter implements ResourceGrantWriter {
  private static final String SYSTEM_GRANTOR = "system";
  private final RoleGrantStore grants;
  private final GrantTargetValidator targets;
  private final ResourceRoleRegistry resourceRoles;

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void grantSystemRole(
      final RequestContext ctx,
      final GrantSubject subject,
      final String role,
      final ResourceScope scope) {
    if (scope.isGlobal()) {
      throw new IllegalArgumentException(IdentityMessages.LIFECYCLE_GRANT_GLOBAL_SCOPE);
    }
    if (!resourceRoles.isLifecycleRole(role)) {
      throw new IllegalArgumentException(
          IdentityMessages.LIFECYCLE_ROLE_UNREGISTERED.formatted(role));
    }
    final GrantSubjectType holderType = targets.requireValid(null, subject.userId(), scope);
    grants.grant(
        subject.userId(), holderType, role, scope, ctx.requestTime(), SYSTEM_GRANTOR, null);
  }
}
