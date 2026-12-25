package io.trellis.assessment.web.rest.dto.rounds;

import io.trellis.assessment.domain.round.model.ChosenSeats;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** At least one student or guest. */
public record RoundRestrictionRequest(
    @Size(max = 500) List<@NotNull String> studentIds,
    @Size(max = 500) List<@NotNull String> guestIds,
    String reason) {

  public ChosenSeats seats() {
    return new ChosenSeats(studentIds, guestIds);
  }
}
