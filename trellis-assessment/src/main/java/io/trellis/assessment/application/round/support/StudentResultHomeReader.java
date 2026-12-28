package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.HomeResult;
import io.trellis.assessment.api.StudentResultHome;
import io.trellis.assessment.api.StudentResultSummary;
import io.trellis.assessment.application.round.mapper.MyResultMapper;
import io.trellis.assessment.application.round.view.MyResultCountsView;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The same lines the results page and its totals are built from, so the release rules agree. */
@Service
@RequiredArgsConstructor
public class StudentResultHomeReader implements StudentResultHome {
  private final StudentRounds rounds;

  @Override
  public StudentResultSummary summaryOf(final Long studentId, final int limit) {
    final List<AssignmentItem> handedIn =
        rounds.handedInItemsOf(studentId, rounds.handedInRoundIdsOf(studentId));
    final Map<String, AssignmentItem> byId =
        handedIn.stream().collect(Collectors.toMap(AssignmentItem::id, Function.identity()));
    final MyResultCountsView counts = MyResultMapper.toMyResultCountsView(handedIn);
    final List<HomeResult> latest =
        rounds.handInsOf(studentId, null, limit).items().stream()
            .map(place -> byId.get(String.valueOf(place.roundId())))
            .filter(Objects::nonNull)
            .map(MyResultMapper::toHomeResult)
            .toList();
    return new StudentResultSummary(
        counts.handedIn(), counts.waiting(), counts.averageShare(), latest);
  }
}
