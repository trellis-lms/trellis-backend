package io.trellis.assessment.application.gradebook.support;

import io.trellis.assessment.application.gradebook.port.GradebookCandidates;
import io.trellis.assessment.application.gradebook.port.GradebookQueries;
import io.trellis.assessment.application.gradebook.port.GradebookScope;
import io.trellis.assessment.application.link.port.GuestQueries;
import io.trellis.assessment.domain.gradebook.policy.SearchFold;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.identity.api.UserContact;
import io.trellis.identity.api.UserContacts;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Collects, for the caller's own rounds only, what classroom and identity know about their
 * students, and what guests typed about themselves: a fixed number of queries, however many there
 * are.
 */
@Service
@RequiredArgsConstructor
public class GradebookScopes {
  private final GradebookQueries gradebookQueries;
  private final ClassRoster classRoster;
  private final UserContacts userContacts;
  private final GuestQueries guestQueries;

  public GradebookStudents of(final Long ownerId, final String search) {
    final GradebookCandidates candidates = gradebookQueries.candidatesOf(ownerId);
    final Set<Long> students =
        candidates.seats().stream()
            .map(Taker::studentId)
            .filter(Objects::nonNull)
            .collect(Collectors.toCollection(HashSet::new));
    classRoster.activeMembersOf(candidates.classIds()).stream()
        .map(ClassMembership::studentId)
        .forEach(students::add);

    final List<ClassMembership> memberships = classRoster.activeClassesOf(students);
    final Map<Long, ClassHead> heads =
        classRoster.classes(memberships.stream().map(ClassMembership::classId).distinct().toList());
    final List<ClassHead> own =
        heads.values().stream()
            .filter(head -> head.ownerId().equals(ownerId))
            .sorted(
                Comparator.comparing((ClassHead head) -> SearchFold.fold(head.name()))
                    .thenComparing(ClassHead::classId))
            .toList();
    final Map<Long, Long> ranks = new HashMap<>();
    own.forEach(head -> ranks.put(head.classId(), (long) ranks.size()));

    final Set<Taker> seats = new HashSet<>(candidates.seats());
    students.stream().map(Taker::student).forEach(seats::add);
    final Map<Taker, UserContact> contacts = contactsOf(students, seats);
    final Map<Taker, String> sortNames =
        seats.stream()
            .collect(Collectors.toMap(seat -> seat, seat -> sortNameOf(contacts.get(seat))));
    final GradebookScope scope =
        new GradebookScope(
            ownerId,
            sortNames,
            memberships.stream()
                .filter(membership -> ranks.containsKey(membership.classId()))
                .map(
                    membership ->
                        new GradebookScope.Membership(
                            membership.classId(),
                            membership.studentId(),
                            ranks.get(membership.classId())))
                .toList(),
            search == null ? null : matching(contacts, search));
    return new GradebookStudents(
        scope,
        contacts,
        own.stream().collect(Collectors.toMap(ClassHead::classId, ClassHead::name)));
  }

  private Map<Taker, UserContact> contactsOf(final Set<Long> students, final Set<Taker> seats) {
    final Map<Taker, UserContact> contacts = new HashMap<>();
    userContacts
        .contactsOf(students)
        .forEach((id, contact) -> contacts.put(Taker.student(id), contact));
    guestQueries
        .contactsOf(seats.stream().map(Taker::guestId).filter(Objects::nonNull).toList())
        .forEach(
            (id, guest) ->
                contacts.put(Taker.guest(id), new UserContact(guest.name(), guest.email())));
    return contacts;
  }

  /** Plain containment, so {@code %} and {@code _} stand for themselves. */
  private static Set<Taker> matching(final Map<Taker, UserContact> contacts, final String search) {
    final String wanted = SearchFold.fold(search);
    return contacts.entrySet().stream()
        .filter(
            entry ->
                contains(entry.getValue().name(), wanted)
                    || contains(entry.getValue().email(), wanted))
        .map(Map.Entry::getKey)
        .collect(Collectors.toSet());
  }

  private static boolean contains(final String text, final String wanted) {
    return text != null && SearchFold.fold(text).contains(wanted);
  }

  private static String sortNameOf(final UserContact contact) {
    return contact == null ? "" : SearchFold.fold(contact.name());
  }
}
