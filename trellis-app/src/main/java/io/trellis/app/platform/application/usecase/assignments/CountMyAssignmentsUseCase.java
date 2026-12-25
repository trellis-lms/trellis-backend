package io.trellis.app.platform.application.usecase.assignments;

import io.micrometer.observation.annotation.Observed;
import io.trellis.app.platform.application.support.MyUserId;
import io.trellis.app.platform.dto.assignments.AssignmentCounts;
import io.trellis.assessment.api.AssignmentFeed;
import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The numbers per group of the caller's to-do list, over every module. */
@Service
@RequiredArgsConstructor
public class CountMyAssignmentsUseCase {
  private final List<AssignmentFeed> feeds;

  @RequiresPermission(anyOf = AssessmentPermissions.ASSIGNMENT_READ)
  @Transactional(readOnly = true)
  @Observed(name = "assignment.count")
  public AssignmentCounts execute(final RequestContext ctx) {
    final Long studentId = MyUserId.of(ctx);
    final Map<AssignmentGroup, Long> counts =
        feeds.stream()
            .flatMap(feed -> feed.countsOf(studentId).entrySet().stream())
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, Long::sum));

    return new AssignmentCounts(
        counts.getOrDefault(AssignmentGroup.TO_DO, 0L),
        counts.getOrDefault(AssignmentGroup.AGAIN, 0L),
        counts.getOrDefault(AssignmentGroup.UPCOMING, 0L),
        counts.getOrDefault(AssignmentGroup.DONE, 0L));
  }
}
