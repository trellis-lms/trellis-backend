package io.trellis.classroom.application.teachingclass.mapper;

import io.trellis.classroom.application.teachingclass.view.ClassInviteView;
import io.trellis.classroom.application.teachingclass.view.ClassMemberView;
import io.trellis.classroom.application.teachingclass.view.MemberRecord;
import io.trellis.classroom.application.teachingclass.view.MyClassListItemView;
import io.trellis.classroom.application.teachingclass.view.MyClassRecord;
import io.trellis.classroom.application.teachingclass.view.MyClassView;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import java.time.Instant;
import java.util.List;

public final class RosterMapper {
  private RosterMapper() {}

  public static ClassMemberView toMemberView(final MemberRecord member, final String name) {
    return new ClassMemberView(
        member.studentId().toString(), name, member.joinedAt(), member.removedAt());
  }

  public static ClassInviteView toInviteView(
      final ClassInvite invite, final Instant now, final String acceptedByName) {
    return new ClassInviteView(
        invite.id().toString(),
        invite.code().display(),
        invite.statusAt(now),
        invite.expiresAt(),
        invite.createdAt(),
        invite.acceptedAt(),
        acceptedByName,
        invite.revokedAt());
  }

  public static MyClassListItemView toMyClassListItemView(
      final MyClassRecord record, final String teacherName) {
    return new MyClassListItemView(
        record.classId().toString(),
        record.name(),
        record.description(),
        teacherName,
        record.archived(),
        record.joinedAt(),
        record.studentCount());
  }

  public static MyClassView toMyClassView(
      final MyClassRecord record, final String teacherName, final List<String> classmates) {
    return new MyClassView(
        record.classId().toString(),
        record.name(),
        record.description(),
        teacherName,
        record.archived(),
        record.joinedAt(),
        classmates);
  }
}
