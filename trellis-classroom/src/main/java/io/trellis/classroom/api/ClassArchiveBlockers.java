package io.trellis.classroom.api;

import java.util.List;

/**
 * Implemented by modules that give work to a class (exam rounds, video assignments). Archiving asks
 * every implementation and is refused while any reports open work. None exists yet.
 */
public interface ClassArchiveBlockers {
  /** Called while the class row is locked; must not change anything. */
  List<ClassArchiveBlocker> blockersOf(Long classId);
}
