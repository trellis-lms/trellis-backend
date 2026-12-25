package io.trellis.learningcontent.application.videolesson.port;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import java.time.Instant;
import java.util.Collection;

public interface VideoLessonQueries {
  /**
   * One keyset page of one teacher's lessons, filtered, ordered and cut in the database.
   *
   * @param namedClassIds classes whose name matches the search text; lessons given to them match
   *     too
   * @param overdueIds lessons with an overdue student, used only when the filter asks for them
   * @param now what tells an active assignment from an ended one
   */
  CursorPage<VideoLesson> page(
      long ownerId,
      VideoLessonFilter filter,
      Collection<Long> namedClassIds,
      Collection<Long> overdueIds,
      Instant now);
}
