package io.trellis.assessment.application.questionset.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.dto.AccessPath;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.questionset.mapper.QuestionSetReadMapper;
import io.trellis.assessment.application.questionset.port.QuestionSetShares;
import io.trellis.assessment.application.questionset.view.SharedQuestionSetPageView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.OffsetPage;
import io.trellis.identity.api.UserDisplayNames;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The exams other people shared with the caller, at their latest revision. */
@Service
@RequiredArgsConstructor
public class ListSharedQuestionSetsUseCase {

  private final QuestionSetShares shares;
  private final UserDisplayNames displayNames;

  @RequiresPermission(anyOf = AssessmentPermissions.QUESTION_SET_VIEW)
  @Transactional(readOnly = true)
  @Observed(name = "question-set.shared-list")
  public SharedQuestionSetPageView execute(
      final RequestContext ctx, final ListSharedQuestionSetsQuery query) {
    final Long userId = Caller.ownerId(ctx);
    final OffsetPage<QuestionSetShares.SharedExam> page =
        shares.sharedWith(userId, query.search(), query.subject(), query.page(), query.size());

    final Map<Long, String> names =
        displayNames.namesOf(
            page.items().stream().map(QuestionSetShares.SharedExam::ownerId).distinct().toList());
    return new SharedQuestionSetPageView(
        page.items().stream()
            .map(
                exam ->
                    QuestionSetReadMapper.toSharedView(
                        exam, names.get(exam.ownerId()), List.of(AccessPath.SHARED)))
            .toList(),
        page.page(),
        page.size(),
        page.total(),
        shares.subjectsSharedWith(userId));
  }
}
