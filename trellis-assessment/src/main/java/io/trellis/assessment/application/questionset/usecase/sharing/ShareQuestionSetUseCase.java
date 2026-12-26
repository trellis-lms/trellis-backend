package io.trellis.assessment.application.questionset.usecase.sharing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.questionset.mapper.QuestionSetReadMapper;
import io.trellis.assessment.application.questionset.port.QuestionSetShares;
import io.trellis.assessment.application.questionset.support.QuestionSetLoader;
import io.trellis.assessment.application.questionset.view.QuestionSetShareView;
import io.trellis.assessment.domain.questionset.model.QuestionSet;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.UserAccounts;
import io.trellis.identity.api.UserContacts;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shares an exam, read-only, with the teacher behind an address: a colleague who may reuse it,
 * never a student, who sees a paper only inside its round. Sharing twice changes nothing.
 */
@Service
@RequiredArgsConstructor
public class ShareQuestionSetUseCase {
  static final String AUDIT_ACTION = "question-set.shared";
  static final int MAX_SHARES = 100;

  private final QuestionSetLoader loader;
  private final QuestionSetShares shares;
  private final UserAccounts accounts;
  private final UserContacts contacts;
  private final Clock clock;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_MANAGE)
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = ShareAudit.AGGREGATE_TYPE,
      aggregateId = "#result.auditId()")
  @Observed(name = "question-set.share")
  public Shared execute(final RequestContext ctx, final String id, final String email) {
    final QuestionSet questionSet = loader.requireOwned(ctx, id);
    // Checked before the address is looked up, so a full exam tells nothing about it.
    if (shares.count(questionSet.id()) >= MAX_SHARES) {
      throw AssessmentErrors.questionSetShareLimit(MAX_SHARES);
    }
    final Long userId =
        accounts
            .activeHolderByEmail(email, AssessmentPermissions.QUESTION_SET_VIEW)
            .filter(found -> !found.equals(questionSet.ownerId()))
            .orElseThrow(AssessmentErrors::questionSetShareRefused);

    shares.add(questionSet.id(), userId, clock.instant().truncatedTo(ChronoUnit.MICROS));
    return new Shared(
        QuestionSetReadMapper.toShareView(
            shares.find(questionSet.id(), userId).orElseThrow(),
            contacts.contactsOf(List.of(userId)).get(userId)),
        ShareAudit.idOf(questionSet.id(), userId));
  }

  /** What the caller is told, and the exam and person the audit row names. */
  public record Shared(QuestionSetShareView share, String auditId) {}
}
