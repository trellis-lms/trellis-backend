package io.trellis.learningcontent.application.video.usecase.library;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.SavedPosition;
import io.trellis.learningcontent.application.video.port.VideoLibraryRepository;
import io.trellis.learningcontent.application.video.port.VideoStudyTimeRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.policy.WatchTime;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saves where the learner is in a video of their library, and counts the watching since the last
 * save toward today's study time. The player calls this every few seconds, so it stays small and
 * the last write wins: an old tab may overwrite a newer position, which costs a few seconds of
 * resume and is not worth a version conflict.
 */
@Service
@RequiredArgsConstructor
public class RecordVideoPositionUseCase {
  private final VideoLibraryRepository library;
  private final VideoLearners learners;
  private final VideoStudyTimeRepository studyTime;
  private final ValidationPipeline<RecordVideoPositionCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video.library.position.record")
  public void execute(
      final RequestContext ctx,
      final String videoIdText,
      final RecordVideoPositionCommand command) {
    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);
    validationPipeline.validate(ctx, command);

    final VideoLearner learner = learners.resolve(ctx);
    final Instant now = DatabaseInstants.now(clock);
    final SavedPosition saved =
        library
            .recordPosition(learner.id(), videoId, command.positionMs(), now)
            .orElseThrow(() -> VideoErrors.libraryEntryNotFound(videoIdText));
    final Duration watched =
        WatchTime.between(
            saved.previousPositionMs(), saved.previousSave(), saved.positionMs(), now);
    if (watched.toMillis() > 0) {
      studyTime.addWatched(
          learner.id(), StudyDay.of(now, ZoneId.of(learner.timeZone())), watched.toMillis(), now);
    }
  }
}
