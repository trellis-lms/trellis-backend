package io.trellis.app.support;

import io.trellis.classroom.api.ClassArchiveBlocker;
import io.trellis.classroom.api.ClassArchiveBlockers;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestComponent;

/**
 * Stands in for the modules that will give work to a class (exam rounds, video assignments): a test
 * marks a class as having open work. Blocks nothing until a test says so, so it lives in the shared
 * context and adds no context of its own.
 */
@TestComponent
public class ClassArchiveBlockersProbe implements ClassArchiveBlockers {
  private final Map<Long, List<ClassArchiveBlocker>> open = new ConcurrentHashMap<>();

  public void block(final Long classId, final ClassArchiveBlocker blocker) {
    open.put(classId, List.of(blocker));
  }

  public void clear(final Long classId) {
    open.remove(classId);
  }

  @Override
  public List<ClassArchiveBlocker> blockersOf(final Long classId) {
    return open.getOrDefault(classId, List.of());
  }
}
