package io.trellis.learningcontent.application.video.usecase.noting;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.VideoLibraryQueries;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.usecase.library.LibraryPageRequest;
import io.trellis.learningcontent.application.video.view.VideoNoteView;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One keyset page of the caller's notes on one video, in timeline order. */
@Service
@RequiredArgsConstructor
public class ListVideoNotesUseCase {
  private final VideoLibraryQueries queries;
  private final VideoLearners learners;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "video.note.list")
  public CursorPage<VideoNoteView> execute(
      final RequestContext ctx, final String videoIdText, final LibraryPageRequest query) {
    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);

    return queries.pageNotes(learners.resolve(ctx).id(), videoId, query.after(), query.first());
  }
}
