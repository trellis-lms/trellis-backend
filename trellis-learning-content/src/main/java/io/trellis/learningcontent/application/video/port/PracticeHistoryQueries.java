package io.trellis.learningcontent.application.video.port;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.application.video.view.PracticeHistoryEntryView;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.util.List;

/**
 * Read-only queries over a learner's practice answers that answer straight with views (ADR 0004).
 */
public interface PracticeHistoryQueries {
  /** Most (kind, segment) pairs one video can return: three kinds over a long transcript. */
  int MAX_LATEST = 3_000;

  /**
   * One keyset page of the learner's answers, newest first; {@code videoId} and {@code kind} are
   * optional filters.
   */
  CursorPage<PracticeHistoryEntryView> page(
      Long learnerId, YoutubeVideoId videoId, PracticeExerciseKind kind, String after, int limit);

  /** The newest answer of each (kind, segment) of one video, in one statement. */
  List<PracticeHistoryEntryView> latestPerSegment(Long learnerId, YoutubeVideoId videoId);
}
