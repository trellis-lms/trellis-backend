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

  /** Active memberships of the given students. */
  List<ClassMembership> activeClassesOf(Collection<Long> studentIds);

  /** The classes that exist among the given ids, by id. */
  Map<Long, ClassHead> classes(Collection<Long> classIds);
}
