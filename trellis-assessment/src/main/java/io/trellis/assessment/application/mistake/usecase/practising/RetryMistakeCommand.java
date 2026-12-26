package io.trellis.assessment.application.mistake.usecase.practising;

import java.util.List;

/**
 * One answer given from the notebook.
 *
 * @param clientRetryId the client's id for it, so an answer sent twice is stored once
 * @param optionIds with {@code text} both null, the student gave up
 */
public record RetryMistakeCommand(String clientRetryId, List<String> optionIds, String text) {
  public RetryMistakeCommand {
    optionIds = optionIds == null ? null : List.copyOf(optionIds);
  }
}
