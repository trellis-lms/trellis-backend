package io.trellis.assessment.application.round.support;

import io.trellis.assessment.application.link.port.GuestQueries;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.identity.api.UserDisplayNames;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The names seats are shown by: an account's display name, or what a guest typed. */
@Service
@RequiredArgsConstructor
public class TakerNames {
  private final UserDisplayNames displayNames;
  private final GuestQueries guestQueries;

  /**
   * @param guestEmail what a guest typed, or null; an account's address is not shown with its seat
   * @param detailsClearedAt when a guest's name and email were cleared, or null; the name is then
   *     empty
   */
  public record SeatName(String name, String guestEmail, Instant detailsClearedAt) {
    public static final SeatName UNKNOWN = new SeatName("", null, null);

    /** Without the name and the email, which never reach a log. */
    @Override
    public String toString() {
      return "SeatName[redacted]";
    }
  }

  /** One query per source; a seat with no known name is left out. */
  public Map<Taker, SeatName> of(final Collection<Taker> takers) {
    final List<Long> students =
        takers.stream().map(Taker::studentId).filter(Objects::nonNull).toList();
    final List<Long> guests = takers.stream().map(Taker::guestId).filter(Objects::nonNull).toList();

    final Map<Taker, SeatName> names = new HashMap<>();
    displayNames
        .namesOf(students)
        .forEach((id, name) -> names.put(Taker.student(id), new SeatName(name, null, null)));
    guestQueries
        .contactsOf(guests)
        .forEach(
            (id, contact) ->
                names.put(Taker.guest(id), new SeatName(contact.name(), contact.email(), null)));
    guestQueries
        .detailsClearedAtOf(guests)
        .forEach((id, at) -> names.put(Taker.guest(id), new SeatName("", null, at)));
    return names;
  }
}
