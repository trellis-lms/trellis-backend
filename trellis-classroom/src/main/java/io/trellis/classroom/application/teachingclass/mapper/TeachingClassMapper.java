package io.trellis.classroom.application.teachingclass.mapper;

import io.trellis.classroom.application.teachingclass.view.ClassCounts;
import io.trellis.classroom.application.teachingclass.view.ClassView;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;

public final class TeachingClassMapper {
  private TeachingClassMapper() {}

  public static ClassView toClassView(
      final TeachingClass teachingClass, final ClassCounts counts, final String teacherName) {
    return new ClassView(
        teachingClass.id().toString(),
        teachingClass.name(),
        teachingClass.description(),
        teacherName,
        teachingClass.isArchived(),
        teachingClass.archivedAt(),
        teachingClass.version(),
        counts.students(),
        counts.openInvites(),
        teachingClass.createdAt(),
        teachingClass.updatedAt());
  }
}
