package io.trellis.app.platform.infrastructure.authorization;

import io.trellis.assessment.api.security.AssessmentScopes;
import io.trellis.identity.application.port.GrantResourceLookup;
import org.springframework.stereotype.Component;

/**
 * Registers the {@code question-set} scope type (ADR 0015). Question sets do not exist yet, so no
 * id resolves and a grant is refused as "resource not found"; the question-set story replaces this
 * with a real existence check.
 */
@Component
public class QuestionSetGrantResourceLookup implements GrantResourceLookup {
  @Override
  public String scopeType() {
    return AssessmentScopes.QUESTION_SET;
  }

  @Override
  public boolean exists(final String resourceId) {
    return false;
  }
}
