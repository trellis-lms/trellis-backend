package io.trellis.learningcontent.application.review.usecase.overview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.ReviewQueries;
import io.trellis.learningcontent.application.review.view.ForecastDayView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.domain.review.policy.ReviewLimits;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * How many cards come due on each of the next study days, overdue ones today. Every day of the
 * window is listed, also the empty ones, so the chart needs no gaps filled.
 */
@Service
@RequiredArgsConstructor
public class GetForecastUseCase {
  private final VideoLearners learners;
  private final ReviewQueries queries;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.forecast.get")
  public List<ForecastDayView> execute(final RequestContext ctx, final int days) {
    final Violations violations = new Violations();
    violations.check(
        days >= 1 && days <= ReviewLimits.FORECAST_MAX_DAYS,
        "days",
        VideoValidationCodes.OUT_OF_RANGE,
        "days must be between 1 and 60");
    violations.throwIfAny();
    final VideoLearner learner = learners.resolve(ctx);
    final LocalDate today = StudyDay.of(DatabaseInstants.now(clock), ZoneId.of(learner.timeZone()));
    final Map<LocalDate, Integer> counts = new HashMap<>();
    for (final ReviewQueries.DayCount row :
        queries.forecast(learner.id(), learner.timeZone(), today, days)) {
      counts.put(row.day(), row.count());
    }
    return Stream.iterate(today, day -> day.plusDays(1))
        .limit(days)
        .map(day -> new ForecastDayView(day, counts.getOrDefault(day, 0)))
        .toList();
  }
}
