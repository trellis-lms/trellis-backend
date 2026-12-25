package io.trellis.classroom.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;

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

  /**
   * The same as {@link #classes}, holding those classes against archive and restore until the
   * caller's transaction ends. A module that gives work to a class asks this way, so the class it
   * found active cannot be archived before the work is committed. Needs a transaction.
   */
  Map<Long, ClassHead> lockClasses(Collection<Long> classIds);

  /** The classes that exist among the given ids, by id. */
  Map<Long, ClassHead> classes(Collection<Long> classIds);
}
