package io.trellis.identity.application.usecase.feedback;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.page.PageSize;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.FeedbackFilter;
import io.trellis.identity.application.port.FeedbackQueries;
import io.trellis.identity.application.support.FeedbackFilters;
import io.trellis.identity.application.view.AdminFeedback;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One keyset page of feedback, newest first, with who sent each. */
@Service
@RequiredArgsConstructor
public class ListFeedbackUseCase {
  private final FeedbackQueries queries;
  private final FeedbackFilters filters;

  @SecurityAudited(value = SecurityAction.PLATFORM_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.FEEDBACK_MANAGE)
  @Transactional(readOnly = true)
  @Observed(name = "identity.feedback.list")
  public CursorPage<AdminFeedback> execute(
      final RequestContext ctx,
      final ListFeedbackQuery query,
      final String after,
      final int first) {
    PageSize.require(first);

    final FeedbackFilter filter = filters.of(query);

    return queries.page(filter, after, first);
  }
}
