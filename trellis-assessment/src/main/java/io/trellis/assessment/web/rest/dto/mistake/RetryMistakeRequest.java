package io.trellis.assessment.web.rest.dto.mistake;

import io.trellis.assessment.application.mistake.usecase.practising.RetryMistakeCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * An answer given again: the chosen option ids (for statements, those judged true) or the typed
 * text. With both left out the student gave up.
 */
public record RetryMistakeRequest(
    @NotNull @NotBlank @Size(max = 64) String clientRetryId,
    @Size(max = 100) List<@NotNull @Size(max = 64) String> optionIds,
    @Size(max = 2000) String text) {

  public RetryMistakeCommand toCommand() {
    return new RetryMistakeCommand(clientRetryId, optionIds, text);
  }
}
