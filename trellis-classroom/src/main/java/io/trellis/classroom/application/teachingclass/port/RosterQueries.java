package io.trellis.classroom.application.teachingclass.port;

import io.trellis.classroom.application.teachingclass.view.ClassSeatRecord;
import io.trellis.classroom.application.teachingclass.view.MemberRecord;
import io.trellis.classroom.application.teachingclass.view.MyClassRecord;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.common.page.CursorPage;
import java.util.List;
import java.util.Optional;

public interface RosterQueries {
  /** Members in the order they joined; removed ones only when asked. */
  CursorPage<MemberRecord> pageMembers(
      Long classId, boolean includeRemoved, String after, int limit);

  /** Codes of the class, newest first. */
  CursorPage<ClassInvite> pageInvites(Long classId, String after, int limit);

  /** The classes the student is an active member of, latest joined first. */
  List<MyClassRecord> classesOf(Long studentId);

  /** The class, when the student is an active member of it. */
  Optional<MyClassRecord> classOf(Long classId, Long studentId);

  /** The places of the class's active members. */
  List<ClassSeatRecord> activeSeatsOf(Long classId);
}
