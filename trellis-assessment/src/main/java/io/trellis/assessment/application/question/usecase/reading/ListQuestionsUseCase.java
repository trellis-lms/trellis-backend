package io.trellis.assessment.application.question.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.bank.support.QuestionBanks;
import io.trellis.assessment.application.question.port.QuestionFilter;
import io.trellis.assessment.application.question.port.QuestionQueries;
import io.trellis.assessment.application.question.view.QuestionListItemView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The question picker and bank page: every bank of the caller unless one is named. */
@Service
@RequiredArgsConstructor
public class ListQuestionsUseCase {

  private final QuestionQueries questionQueries;
  private final QuestionBanks banks;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_READ)
  @Transactional(readOnly = true)
  @Observed(name = "question.list")
  public CursorPage<QuestionListItemView> execute(
      final RequestContext ctx, final ListQuestionsQuery query) {
    final Long bankId =
        query.bankId() == null ? null : banks.requireOwned(ctx, query.bankId()).id();
    final QuestionFilter filter =
        new QuestionFilter(
            bankId,
            blankToNull(query.q()),
            query.type(),
            query.difficulty(),
            blankToNull(query.subject()),
            blankToNull(query.topic()));

    return questionQueries.pageOwnedBy(Caller.ownerId(ctx), filter, query.after(), query.first());
  }

  private static String blankToNull(final String text) {
    return text == null || text.isBlank() ? null : text.strip();
  }
}
