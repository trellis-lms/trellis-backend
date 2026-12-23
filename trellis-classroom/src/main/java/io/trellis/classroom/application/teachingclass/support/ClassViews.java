package io.trellis.classroom.application.teachingclass.support;

import io.trellis.classroom.application.teachingclass.mapper.TeachingClassMapper;
import io.trellis.classroom.application.teachingclass.port.TeachingClassQueries;
import io.trellis.classroom.application.teachingclass.view.ClassCounts;
import io.trellis.classroom.application.teachingclass.view.ClassView;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.identity.api.UserDisplayNames;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Composes the teacher's view of one class: its counts and its teacher's name. */
@Service
@RequiredArgsConstructor
public class ClassViews {
  /** Shown when the owner has no account row, which only a data repair could cause. */
  public static final String UNKNOWN_NAME = "";

  private final TeachingClassQueries classQueries;
  private final UserDisplayNames displayNames;
  private final Clock clock;

  public ClassView viewOf(final TeachingClass teachingClass) {
    final Instant now = clock.instant();
    final ClassCounts counts =
        classQueries
            .countsOf(List.of(teachingClass.id()), now)
            .getOrDefault(teachingClass.id(), ClassCounts.NONE);
    final String teacherName =
        displayNames
            .namesOf(List.of(teachingClass.ownerId()))
            .getOrDefault(teachingClass.ownerId(), UNKNOWN_NAME);
    return TeachingClassMapper.toClassView(teachingClass, counts, teacherName);
  }
}
