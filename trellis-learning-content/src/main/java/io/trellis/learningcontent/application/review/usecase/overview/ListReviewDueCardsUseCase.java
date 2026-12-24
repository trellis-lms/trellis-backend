package io.trellis.learningcontent.application.review.usecase.overview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.ReviewQueries;
import io.trellis.learningcontent.application.review.support.CalendarInput;
import io.trellis.learningcontent.application.review.support.ReviewCardViews;
import io.trellis.learningcontent.application.review.view.ReviewCardView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.usecase.library.LibraryPageRequest;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * One keyset page of the cards falling due on a study day, those the calendar counts on it: today
 * with the overdue ones, a past day with none.
 */
@Service
@RequiredArgsConstructor
public class ListReviewDueCardsUseCase {
  private final VideoLearners learners;
  private final ReviewQueries queries;
  private final ReviewCardViews views;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.days.due.list")
  public CursorPage<ReviewCardView> execute(
      final RequestContext ctx, final String date, final int first, final String after) {
    final LocalDate day = CalendarInput.date(date);
    final LibraryPageRequest page = new LibraryPageRequest(first, after);

    final VideoLearner learner = learners.resolve(ctx);
    final LocalDate today = StudyDay.of(DatabaseInstants.now(clock), ZoneId.of(learner.timeZone()));
    if (day.isBefore(today)) {
      return new CursorPage<>(List.of(), null, false);
    }
    final CursorPage<ReviewCard> cards =
        queries.dueOn(learner.id(), learner.timeZone(), today, day, page.after(), page.first());

    return new CursorPage<>(views.ofAll(cards.items()), cards.nextCursor(), cards.hasNext());
  }
}
