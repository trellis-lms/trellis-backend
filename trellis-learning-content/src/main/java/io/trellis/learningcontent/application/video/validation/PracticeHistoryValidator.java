package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.history.PracticeHistoryRequest;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import org.springframework.stereotype.Component;

/** The optional video filter of the practice history must be a YouTube video id. */
@Component
public class PracticeHistoryValidator implements CommandValidator<PracticeHistoryRequest> {

  @Override
  public void validate(
      final RequestContext ctx, final PracticeHistoryRequest request, final Violations violations) {
    violations.check(
        request.videoId() == null || YoutubeVideoId.isValid(request.videoId()),
        "videoId",
        VideoValidationCodes.INVALID,
        "videoId is invalid");
  }
}
