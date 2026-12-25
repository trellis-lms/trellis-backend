package io.trellis.assessment.application.round.mapper;

import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.HomeResult;
import io.trellis.assessment.api.dto.ResultStatus;
import io.trellis.assessment.application.round.view.MyResultCountsView;
import io.trellis.assessment.application.round.view.MyResultView;
import java.util.List;
import java.util.OptionalDouble;

/**
 * A student's results from their lines about the rounds, so the release rules stay in one place.
 */
public final class MyResultMapper {
  private MyResultMapper() {}

  public static MyResultView toMyResultView(final AssignmentItem item) {
    return new MyResultView(
        item.resultAttemptId() == null ? item.lastHandedInAttemptId() : item.resultAttemptId(),
        item.name(),
        item.title(),
        item.className(),
        item.lastHandedInAt(),
        item.late(),
        item.resultStatus(),
        item.score(),
        item.maxScore());
  }

  public static HomeResult toHomeResult(final AssignmentItem item) {
    final MyResultView view = toMyResultView(item);
    return new HomeResult(
        view.attemptId(),
        view.name(),
        view.examTitle(),
        view.className(),
        view.submittedAt(),
        view.late(),
        view.resultStatus(),
        view.score(),
        view.maxScore());
  }

  public static MyResultCountsView toMyResultCountsView(final List<AssignmentItem> handedIn) {
    final long released =
        handedIn.stream().filter(item -> item.resultStatus() == ResultStatus.RELEASED).count();
    final OptionalDouble average =
        handedIn.stream()
            .filter(item -> item.score() != null && item.maxScore() != null)
            .filter(item -> item.maxScore().signum() > 0)
            .mapToDouble(item -> item.score().doubleValue() / item.maxScore().doubleValue())
            .average();
    return new MyResultCountsView(
        handedIn.size(),
        handedIn.size() - released,
        average.isPresent() ? average.getAsDouble() : null);
  }
}
