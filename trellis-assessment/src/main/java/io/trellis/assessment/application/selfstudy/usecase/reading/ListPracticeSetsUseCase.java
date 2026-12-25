package io.trellis.assessment.application.selfstudy.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.selfstudy.mapper.PracticeSetMapper;
import io.trellis.assessment.application.selfstudy.port.PracticeSetQueries;
import io.trellis.assessment.application.selfstudy.view.PracticeSetHead;
import io.trellis.assessment.application.selfstudy.view.PracticeSetListItemView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.selfstudy.model.QuestionRecord;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListPracticeSetsUseCase {
  private final PracticeSetQueries queries;

  @RequiresPermission(anyOf = AssessmentPermissions.PRACTICE_SET_USE)
  @Transactional(readOnly = true)
  @Observed(name = "practice-set.list")
  public CursorPage<PracticeSetListItemView> execute(
      final RequestContext ctx, final ListPracticeSetsQuery query) {
    final CursorPage<PracticeSetHead> page =
        queries.page(Caller.ownerId(ctx), query.search(), query.after(), query.first());

    final Map<Long, List<QuestionRecord>> records =
        queries.questionRecords(page.items().stream().map(PracticeSetHead::id).toList()).stream()
            .collect(Collectors.groupingBy(QuestionRecord::setId));
    return page.map(
        head -> PracticeSetMapper.toListItemView(head, records.getOrDefault(head.id(), List.of())));
  }
}
