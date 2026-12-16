package io.trellis.app.platform.infrastructure.authorization;

import io.trellis.assessment.api.security.AssessmentScopes;
import io.trellis.identity.application.port.GrantResourceLookup;
import org.springframework.stereotype.Component;

/**
 * Registers the {@code class} scope type (ADR 0015). No module owns classes yet, so no id resolves
 * and a grant is refused as "resource not found" until the owning module supplies the lookup.
 */
@Component
public class ClassGrantResourceLookup implements GrantResourceLookup {
  @Override
  public String scopeType() {
    return AssessmentScopes.CLASS;
  }

  @Override
  public boolean exists(final String resourceId) {
    return false;
  }
}
