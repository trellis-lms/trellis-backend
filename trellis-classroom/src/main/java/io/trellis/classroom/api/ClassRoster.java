package io.trellis.classroom.api;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Rosters for other modules: who is in which class. Every method answers many classes or students
 * in one query, because rounds, video assignments and home pages ask for many at once. Archived
 * classes are included and marked in {@link ClassHead}, so results stay readable after archiving.
 */
public interface ClassRoster {
  /** Active members of the given classes; unknown ids give nothing. */
  List<ClassMembership> activeMembersOf(Collection<Long> classIds);

  /** The classes the teacher owns, newest first, archived ones included. */
  List<ClassHead> ownedBy(Long ownerId);

  /** Active memberships of the given students. */
  List<ClassMembership> activeClassesOf(Collection<Long> studentIds);

  /** Every class the student is or has been in. */
  List<ClassPlace> placesOf(Long studentId);

  /**
   * The same as {@link #classes}, holding those classes against archive and restore until the
   * caller's transaction ends. A module that gives work to a class asks this way, so the class it
   * found active cannot be archived before the work is committed. Needs a transaction.
   */
  Map<Long, ClassHead> lockClasses(Collection<Long> classIds);

  /** The classes that exist among the given ids, by id. */
  Map<Long, ClassHead> classes(Collection<Long> classIds);

  /**
   * Splits students by the class a notice about work given to {@code classIds} names: of those
   * classes the student is an active member of, the first that is not archived, else the first, in
   * the order given. Every student is in exactly one of the audiences.
   */
  default List<ClassAudience> audiencesOf(
      final Collection<Long> studentIds, final List<Long> classIds) {
    final Map<Long, ClassHead> heads = classes(classIds);
    final Map<Long, Set<Long>> memberOf =
        activeClassesOf(studentIds).stream()
            .collect(
                Collectors.groupingBy(
                    ClassMembership::studentId,
                    Collectors.mapping(ClassMembership::classId, Collectors.toSet())));
    // A LinkedHashMap, for its null key: the students in none of the classes.
    final Map<String, List<Long>> byName = new LinkedHashMap<>();
    for (final Long studentId : studentIds) {
      final Set<Long> own = memberOf.getOrDefault(studentId, Set.of());
      final List<ClassHead> shared =
          classIds.stream().filter(own::contains).map(heads::get).toList();
      final String name =
          shared.stream()
              .filter(head -> !head.archived())
              .findFirst()
              .or(() -> shared.stream().findFirst())
              .map(ClassHead::name)
              .orElse(null);
      byName.computeIfAbsent(name, key -> new ArrayList<>()).add(studentId);
    }
    return byName.entrySet().stream()
        .map(entry -> new ClassAudience(entry.getKey(), entry.getValue()))
        .toList();
  }
}
