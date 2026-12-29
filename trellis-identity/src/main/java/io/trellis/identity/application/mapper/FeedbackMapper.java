package io.trellis.identity.application.mapper;

import io.trellis.identity.application.usecase.feedback.SendFeedbackCommand;
import io.trellis.identity.application.view.AdminFeedback;
import io.trellis.identity.domain.feedback.FeedbackState;
import io.trellis.identity.domain.feedback.NewFeedback;
import java.time.Instant;

public final class FeedbackMapper {
  private static final String WINDOWS_LINE_END = "\r\n";
  private static final String LINE_END = "\n";

  private FeedbackMapper() {}

  public static NewFeedback toNewFeedback(
      final Long userId, final SendFeedbackCommand command, final Instant now) {
    return new NewFeedback(
        userId,
        command.kind(),
        command.message().replace(WINDOWS_LINE_END, LINE_END).strip(),
        command.pagePath(),
        command.uiLanguage(),
        now);
  }

  /** The view after a state change that advanced the version by one. */
  public static AdminFeedback toChangedFeedback(
      final AdminFeedback current, final FeedbackState state, final Instant now) {
    return new AdminFeedback(
        current.id(),
        current.kind(),
        state,
        current.message(),
        current.pagePath(),
        current.uiLanguage(),
        current.version() + 1,
        current.createdAt(),
        now,
        current.senderId(),
        current.senderName(),
        current.senderEmail());
  }
}
