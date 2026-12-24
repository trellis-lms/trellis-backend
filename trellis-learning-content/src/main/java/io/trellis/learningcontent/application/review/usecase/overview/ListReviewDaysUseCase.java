package io.trellis.learningcontent.application.review.usecase.overview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.ReviewQueries;
import io.trellis.learningcontent.application.review.support.CalendarInput;
import io.trellis.learningcontent.application.review.view.ReviewDayView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.policy.StudyMinutes;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every study day of one month: what was answered, and from today on what falls due. The due counts
 * are the forecast's own, so the two never disagree.
 */
@Service
@RequiredArgsConstructor
public class ListReviewDaysUseCase {
  private final VideoLearners learners;
  private final ReviewQueries queries;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.days.list")
  public List<ReviewDayView> execute(final RequestContext ctx, final String month) {
    final YearMonth asked = CalendarInput.month(month);
    final LocalDate first = asked.atDay(1);
    final LocalDate last = asked.atEndOfMonth();

    final VideoLearner learner = learners.resolve(ctx);
    final LocalDate today = StudyDay.of(DatabaseInstants.now(clock), ZoneId.of(learner.timeZone()));
    final Map<LocalDate, ReviewQueries.DayAnswers> answers =
        queries.answersByDay(learner.id(), first, last).stream()
            .collect(Collectors.toMap(ReviewQueries.DayAnswers::day, Function.identity()));
    final Map<LocalDate, Integer> due = dueCounts(learner, today, last);

    return first
        .datesUntil(last.plusDays(1))
        .map(
            day ->
                viewOf(
                    day, answers.get(day), day.isBefore(today) ? null : due.getOrDefault(day, 0)))
        .toList();
  }

  private Map<LocalDate, Integer> dueCounts(
      final VideoLearner learner, final LocalDate today, final LocalDate last) {
    if (last.isBefore(today)) {
      return Map.of();
    }
    final int days = (int) ChronoUnit.DAYS.between(today, last) + 1;
    return queries.forecast(learner.id(), learner.timeZone(), today, days).stream()
        .collect(Collectors.toMap(ReviewQueries.DayCount::day, ReviewQueries.DayCount::count));
  }

  private static ReviewDayView viewOf(
      final LocalDate day, final ReviewQueries.DayAnswers answers, final Integer due) {
    if (answers == null) {
      return new ReviewDayView(day, 0, new ReviewDayView.DayRatingsView(0, 0, 0, 0), 0, due);
    }
    return new ReviewDayView(
        day,
        answers.answers(),
        new ReviewDayView.DayRatingsView(
            answers.again(), answers.hard(), answers.good(), answers.easy()),
        StudyMinutes.spent(answers.durationMs()),
        due);
  }
}
