package io.trellis.learningcontent.application.video.usecase.library;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.VideoLibraryRepository;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Takes a video off the caller's recent list. The notes of the video stay, so opening it again
 * brings them back. Deleting what is already gone is not an error: the end state is what was asked.
 */
@Service
@RequiredArgsConstructor
public class RemoveLibraryVideoUseCase {
  private final VideoLibraryRepository library;
  private final VideoLearners learners;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video.library.remove")
  public void execute(final RequestContext ctx, final String videoIdText) {
    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);

    library.remove(learners.resolve(ctx).id(), videoId);
  }
}
