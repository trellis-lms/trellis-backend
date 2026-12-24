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
import io.trellis.learningcontent.application.review.view.ReviewDayAnswerView;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.usecase.library.LibraryPageRequest;
import io.trellis.learningcontent.domain.review.model.ReviewLog;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import java.time.LocalDate;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One keyset page of a study day's answers, newest first; an answer taken back is left out. */
@Service
@RequiredArgsConstructor
public class ListReviewDayAnswersUseCase {
  private final VideoLearners learners;
  private final ReviewQueries queries;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.days.answers.list")
  public CursorPage<ReviewDayAnswerView> execute(
      final RequestContext ctx, final String date, final int first, final String after) {
    final LocalDate day = CalendarInput.date(date);
    final LibraryPageRequest page = new LibraryPageRequest(first, after);

    final VideoLearner learner = learners.resolve(ctx);
    final CursorPage<ReviewLog> answers =
        queries.answersOn(learner.id(), day, page.after(), page.first());
    final Set<Long> kept =
        queries.existingCards(
            learner.id(), answers.items().stream().map(ReviewLog::cardId).toList());

    return answers.map(answer -> viewOf(answer, kept.contains(answer.cardId())));
  }

  private static ReviewDayAnswerView viewOf(final ReviewLog answer, final boolean cardKept) {
    return new ReviewDayAnswerView(
        answer.clientReviewId(),
        cardKept ? String.valueOf(answer.cardId()) : null,
        answer.cardType(),
        answer.word(),
        answer.rating(),
        answer.reviewedAt(),
        answer.durationMs());
  }
}
