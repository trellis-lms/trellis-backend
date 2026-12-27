package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.application.attempt.port.DeviceMonitorQueries;
import io.trellis.assessment.application.link.port.GuestQueries;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.text.SearchFold;
import io.trellis.identity.api.UserContact;
import io.trellis.identity.api.UserContacts;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Names the people of the device monitor and finds them by name. */
@Component
@RequiredArgsConstructor
public class DeviceMonitorPeople {
  private final DeviceMonitorQueries queries;
  private final UserContacts userContacts;
  private final GuestQueries guestQueries;
  private final ClassRoster classRoster;

  /** Who shows on one page, by seat; someone with no account or details left has an empty name. */
  public record Names(Map<Taker, UserContact> contacts, Map<Taker, Map<Long, String>> classes) {
    public String of(final Taker taker) {
      final UserContact contact = contacts.get(taker);
      return contact == null ? "" : contact.name();
    }

    /** The classes of a student among those the round was given to. */
    public List<String> classesOf(final Taker taker, final Collection<Long> roundClassIds) {
      final Map<Long, String> own = classes.getOrDefault(taker, Map.of());
      return roundClassIds.stream().map(own::get).filter(Objects::nonNull).sorted().toList();
    }
  }

  /** The seats among {@code people} whose name or address contains the text. */
  public Set<Long> matching(final Set<Taker> people, final String text) {
    final String wanted = SearchFold.fold(text);
    return contactsOf(people).entrySet().stream()
        .filter(
            entry ->
                contains(entry.getValue().name(), wanted)
                    || contains(entry.getValue().email(), wanted))
        .map(entry -> entry.getKey().seatKey())
        .collect(Collectors.toSet());
  }

  public Names namesOf(final Collection<Taker> people) {
    final Set<Long> students =
        people.stream().map(Taker::studentId).filter(Objects::nonNull).collect(Collectors.toSet());
    final List<ClassMembership> memberships = classRoster.activeClassesOf(students);
    final Map<Long, ClassHead> heads =
        classRoster.classes(memberships.stream().map(ClassMembership::classId).distinct().toList());
    final Map<Taker, Map<Long, String>> classes = new HashMap<>();
    memberships.stream()
        .filter(membership -> heads.containsKey(membership.classId()))
        .forEach(
            membership ->
                classes
                    .computeIfAbsent(
                        Taker.student(membership.studentId()), taker -> new HashMap<>())
                    .put(membership.classId(), heads.get(membership.classId()).name()));
    return new Names(contactsOf(people), classes);
  }

  public Map<Long, List<Long>> classIdsOf(final Collection<Long> roundIds) {
    return queries.classIdsOf(roundIds);
  }

  private Map<Taker, UserContact> contactsOf(final Collection<Taker> people) {
    final Map<Taker, UserContact> contacts = new HashMap<>();
    userContacts
        .contactsOf(
            people.stream()
                .map(Taker::studentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()))
        .forEach((id, contact) -> contacts.put(Taker.student(id), contact));
    guestQueries
        .contactsOf(people.stream().map(Taker::guestId).filter(Objects::nonNull).toList())
        .forEach(
            (id, guest) ->
                contacts.put(Taker.guest(id), new UserContact(guest.name(), guest.email())));
    return contacts;
  }

  private static boolean contains(final String text, final String wanted) {
    return text != null && SearchFold.fold(text).contains(wanted);
  }
}
