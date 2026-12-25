package io.trellis.assessment.application.round.support;

import io.trellis.assessment.application.link.port.GuestQueries;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.identity.api.UserDisplayNames;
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

  /** One query per source; a seat with no known name is left out. */
  public Map<Taker, String> namesOf(final Collection<Taker> takers) {
    final List<Long> students =
        takers.stream().map(Taker::studentId).filter(Objects::nonNull).toList();
    final List<Long> guests = takers.stream().map(Taker::guestId).filter(Objects::nonNull).toList();

    final Map<Taker, String> names = new HashMap<>();
    displayNames.namesOf(students).forEach((id, name) -> names.put(Taker.student(id), name));
    guestQueries
        .contactsOf(guests)
        .forEach((id, contact) -> names.put(Taker.guest(id), contact.name()));
    return names;
  }
}
