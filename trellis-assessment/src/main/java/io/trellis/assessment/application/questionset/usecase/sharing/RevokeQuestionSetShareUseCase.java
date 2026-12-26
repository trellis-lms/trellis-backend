package io.trellis.assessment.application.questionset.usecase.sharing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.questionset.port.QuestionSetShares;
import io.trellis.assessment.application.questionset.support.QuestionSetLoader;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Takes a share away. The person keeps whatever other way they have into the exam. */
@Service
@RequiredArgsConstructor
public class RevokeQuestionSetShareUseCase {
  static final String AUDIT_ACTION = "question-set.share-revoked";

  private final QuestionSetLoader loader;
  private final QuestionSetShares shares;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_MANAGE)
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = ShareAudit.AGGREGATE_TYPE,
      aggregateId = "#result")
  @Observed(name = "question-set.share-revoke")
  public String execute(final RequestContext ctx, final String id, final String shareId) {
    final QuestionSet questionSet = loader.requireOwned(ctx, id);
    final QuestionSetShares.Share share =
        Caller.parseId(shareId)
            .flatMap(found -> shares.findById(questionSet.id(), found))
            .orElseThrow(AssessmentErrors::questionSetShareNotFound);
    shares.remove(share.id());
    return ShareAudit.idOf(questionSet.id(), share.userId());
  }
}
