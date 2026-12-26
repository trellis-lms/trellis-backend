package io.trellis.assessment.application.questionset.support;

import io.trellis.assessment.api.dto.AccessPath;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.questionset.port.EnrollmentAccess;
import io.trellis.assessment.application.questionset.port.QuestionSetRepository;
import io.trellis.assessment.application.questionset.port.QuestionSetShares;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.common.context.RequestContext;
import java.util.EnumSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The one read decision about an exam: the union of the ways in. Losing one way leaves the others.
 * Writing is not decided here; it stays with {@link QuestionSetLoader#requireOwned}.
 */
@Service
@RequiredArgsConstructor
public class QuestionSetAccess {
  private final QuestionSetRepository questionSetRepository;
  private final QuestionSetShares shares;
  private final ShareReading shareReading;
  private final EnrollmentAccess enrollmentAccess;

  public record Access(QuestionSet questionSet, Set<AccessPath> paths) {}

  /** An exam the caller has no way into answers like one that does not exist. */
  public Access requireReadable(final RequestContext ctx, final String id) {
    final Long userId = Caller.ownerId(ctx);
    return Caller.parseId(id)
        .flatMap(questionSetRepository::findById)
        .map(questionSet -> accessOf(ctx, userId, questionSet))
        .filter(access -> !access.paths().isEmpty())
        .orElseThrow(() -> AssessmentErrors.questionSetNotFound(id));
  }

  private Access accessOf(
      final RequestContext ctx, final Long userId, final QuestionSet questionSet) {
    final Set<AccessPath> paths = EnumSet.noneOf(AccessPath.class);
    if (questionSet.ownerId().equals(userId)) {
      paths.add(AccessPath.OWNER);
    }
    if (shares.isShared(questionSet.id(), userId) && shareReading.allowed(ctx)) {
      paths.add(AccessPath.SHARED);
    }
    if (enrollmentAccess.grants(userId, questionSet.id())) {
      paths.add(AccessPath.ENROLLMENT);
    }
    return new Access(questionSet, paths);
  }
}
