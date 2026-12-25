package io.trellis.assessment.application.livechallenge.usecase.reading;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.livechallenge.mapper.LiveChallengeMapper;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeFilter;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeQueries;
import io.trellis.assessment.application.livechallenge.support.LiveViews;
import io.trellis.assessment.application.livechallenge.view.MyLiveChallengeItemView;
import io.trellis.assessment.application.livechallenge.view.MyLiveStandingView;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListMyLiveChallengesUseCase {
  private final LiveChallengeQueries queries;
  private final ClassRoster classRoster;
  private final LiveViews views;

  @SecurityAudited(value = SecurityAction.QUESTION_SET_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.LIVE_CHALLENGE_PLAY)
  @Transactional(readOnly = true)
  @Observed(name = "live-challenge.my-list")
  public CursorPage<MyLiveChallengeItemView> execute(
      final RequestContext ctx, final ListLiveChallengesQuery query) {
    final Long studentId = Caller.ownerId(ctx);
    final Long classId =
        query.classId() == null ? null : Caller.parseId(query.classId()).orElse(0L);
    final List<Long> classIds =
        classRoster.activeClassesOf(List.of(studentId)).stream()
            .map(ClassMembership::classId)
            .toList();
    final CursorPage<LiveChallenge> rooms =
        queries.of(
            studentId,
            classIds,
            new LiveChallengeFilter(null, classId, query.state(), query.first(), query.after()));
    final Map<Long, MyLiveStandingView> mine =
        queries.standingsOf(studentId, rooms.items().stream().map(LiveChallenge::id).toList());
    return views
        .headsOf(rooms)
        .map(head -> LiveChallengeMapper.toMyItemView(head, mine.get(Long.valueOf(head.id()))));
  }
}
