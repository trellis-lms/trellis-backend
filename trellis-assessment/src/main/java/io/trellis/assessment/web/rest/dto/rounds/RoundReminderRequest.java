package io.trellis.assessment.web.rest.dto.rounds;

import io.trellis.assessment.domain.round.model.ChosenSeats;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * @param guestIds read only to refuse them: a guest is never reminded
 */
public record RoundReminderRequest(
    @Size(max = 500) List<@NotNull String> studentIds,
    @Size(max = 500) List<@NotNull String> guestIds,
    String text) {

  public ChosenSeats seats() {
    return new ChosenSeats(studentIds, guestIds);
  }
}
