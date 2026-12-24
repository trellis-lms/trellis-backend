package io.trellis.learningcontent.application.review.usecase.overview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.mapper.ReviewCardMapper;
import io.trellis.learningcontent.application.review.port.ReviewQueries;
import io.trellis.learningcontent.application.review.view.DeckView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The learner's decks with what is due before the next study day, counted in one query. */
@Service
@RequiredArgsConstructor
public class ListDecksUseCase {
  private final VideoLearners learners;
  private final ReviewQueries queries;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.decks.list")
  public List<DeckView> execute(final RequestContext ctx) {
    final VideoLearner learner = learners.resolve(ctx);
    final Instant now = DatabaseInstants.now(clock);
    final Instant nextDay = StudyDay.nextStart(now, ZoneId.of(learner.timeZone()));
    return queries.deckCounts(learner.id(), now, nextDay).stream()
        .map(
            row -> {
              final DeckKind kind = row.videoId() == null ? DeckKind.OWN : DeckKind.VIDEO;
              return new DeckView(
                  ReviewCardMapper.deckIdOf(kind, row.videoId()),
                  kind,
                  kind == DeckKind.OWN ? null : row.title(),
                  row.due(),
                  row.fresh(),
                  row.total());
            })
        .toList();
  }
}
