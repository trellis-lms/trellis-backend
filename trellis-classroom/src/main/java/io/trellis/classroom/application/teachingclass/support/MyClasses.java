package io.trellis.classroom.application.teachingclass.support;

import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.mapper.RosterMapper;
import io.trellis.classroom.application.teachingclass.port.RosterQueries;
import io.trellis.classroom.application.teachingclass.view.MyClassListItemView;
import io.trellis.classroom.application.teachingclass.view.MyClassRecord;
import io.trellis.classroom.application.teachingclass.view.MyClassView;
import io.trellis.identity.api.UserDisplayNames;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The student's side of classes: the ones they are in, with names from one batched lookup. */
@Service
@RequiredArgsConstructor
public class MyClasses {
  private final RosterQueries rosterQueries;
  private final UserDisplayNames displayNames;

  public List<MyClassListItemView> listOf(final Long studentId) {
    final List<MyClassRecord> records = rosterQueries.classesOf(studentId);
    final Set<Long> owners =
        records.stream().map(MyClassRecord::ownerId).collect(Collectors.toSet());
    final Map<Long, String> names = displayNames.namesOf(owners);
    return records.stream()
        .map(
            record ->
                RosterMapper.toMyClassListItemView(
                    record, names.getOrDefault(record.ownerId(), ClassViews.UNKNOWN_NAME)))
        .toList();
  }

  public MyClassListItemView listItemOf(final Long classId, final Long studentId) {
    final MyClassRecord record = requireMember(classId, studentId, classId.toString());
    return RosterMapper.toMyClassListItemView(record, nameOf(record.ownerId()));
  }

  /** Another class, or one the student was removed from, answers the same 404. */
  public MyClassView detailOf(final Long studentId, final String classId) {
    final Long id =
        Caller.parseId(classId).orElseThrow(() -> ClassroomErrors.classNotFound(classId));
    final MyClassRecord record = requireMember(id, studentId, classId);

    final List<Long> members = rosterQueries.activeStudentIdsOf(id);
    final Map<Long, String> names =
        displayNames.namesOf(
            Stream.concat(members.stream(), Stream.of(record.ownerId()))
                .collect(Collectors.toSet()));
    final List<String> classmates =
        members.stream()
            .map(member -> names.getOrDefault(member, ClassViews.UNKNOWN_NAME))
            .toList();
    return RosterMapper.toMyClassView(
        record, names.getOrDefault(record.ownerId(), ClassViews.UNKNOWN_NAME), classmates);
  }

  private MyClassRecord requireMember(
      final Long classId, final Long studentId, final String wireId) {
    return rosterQueries
        .classOf(classId, studentId)
        .orElseThrow(() -> ClassroomErrors.classNotFound(wireId));
  }

  private String nameOf(final Long userId) {
    return displayNames.namesOf(List.of(userId)).getOrDefault(userId, ClassViews.UNKNOWN_NAME);
  }
}
