package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.library.OpenLibraryVideoCommand;
import org.springframework.stereotype.Component;

/** Shape and size rules of a video the learner opened. */
@Component
public class OpenLibraryVideoValidator implements CommandValidator<OpenLibraryVideoCommand> {

  @Override
  public void validate(
      final RequestContext ctx,
      final OpenLibraryVideoCommand command,
      final Violations violations) {
    LibraryVideoRules.check(
        violations,
        "",
        command.videoId(),
        command.title(),
        command.channelName(),
        command.durationSeconds(),
        command.language());
  }
}
