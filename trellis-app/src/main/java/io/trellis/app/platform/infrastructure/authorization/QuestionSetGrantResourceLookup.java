package io.trellis.app.platform.infrastructure.authorization;

import io.trellis.assessment.api.security.AssessmentScopes;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.common.id.EntityIds;
import io.trellis.identity.application.port.GrantResourceLookup;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Registers the {@code question-set} scope type (ADR 0015): a grant may only name a real exam. */
@Component
@RequiredArgsConstructor
public class QuestionSetGrantResourceLookup implements GrantResourceLookup {
  private final QuestionSetRepository questionSetRepository;

  @Override
  public String scopeType() {
    return AssessmentScopes.QUESTION_SET;
  }

  @Override
  public boolean exists(final String resourceId) {
    return questionSetRepository.existsById(EntityIds.parse(resourceId));
  }
}
