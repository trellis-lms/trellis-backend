package io.trellis.learningcontent.application.video.usecase.library;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.VideoLibraryQueries;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.view.LibraryVideoView;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One video of the caller's library, with where they stopped. */
@Service
@RequiredArgsConstructor
public class GetLibraryVideoUseCase {
  private final VideoLibraryQueries queries;
  private final VideoLearners learners;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "video.library.get")
  public LibraryVideoView execute(final RequestContext ctx, final String videoIdText) {
    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);

    return queries
        .find(learners.resolve(ctx).id(), videoId)
        .orElseThrow(() -> VideoErrors.libraryEntryNotFound(videoIdText));
  }
}
