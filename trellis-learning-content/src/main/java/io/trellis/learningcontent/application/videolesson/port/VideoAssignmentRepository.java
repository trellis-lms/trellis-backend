package io.trellis.learningcontent.application.videolesson.port;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Lists are newest first. Every method is one query per table, whatever the number of ids.
 * Cancelled assignments come only by id and in the two paged lists, where the teacher reads them;
 * every other list feeds figures and rules, which they are not part of.
 */
public interface VideoAssignmentRepository {
  /** Stores a new assignment with its classes and returns it with its id. */
  VideoAssignment create(VideoAssignment assignment);

  Optional<VideoAssignment> findById(long id);

  /** Those of the ids that exist, newest first. */
  List<VideoAssignment> ofIds(Collection<Long> ids);

  List<VideoAssignment> ofOwner(long ownerId);

  List<VideoAssignment> ofLesson(long lessonId);

  /** The lesson's assignments, newest first, a page at a time. */
  CursorPage<VideoAssignment> pageOfLesson(long lessonId, String after, int limit);

  List<VideoAssignment> ofLessons(Collection<Long> lessonIds);

  /** The teacher's assignments whose due date has passed. */
  List<VideoAssignment> pastDueOfOwner(long ownerId, Instant now);

  /** Every class the teacher has given a lesson to. */
  List<Long> classIdsGivenBy(long ownerId);

  List<VideoAssignment> ofClass(long classId);

  /** The class's assignments, newest first, a page at a time. */
  CursorPage<VideoAssignment> pageOfClass(long classId, String after, int limit);

  /** Every assignment of any of these classes, each once. */
  List<VideoAssignment> ofClasses(Collection<Long> classIds);

  /**
   * Assignments whose opening time has come and whose notice is not queued, held until the
   * transaction ends; one another transaction holds is skipped.
   */
  List<VideoAssignment> lockUnopened(Instant now, int limit);

  void markOpened(long id, Instant now);

  /**
   * Holds an assignment against being changed or cancelled until the transaction ends. False when
   * it is cancelled. Any number of callers hold it at once.
   */
  boolean holdUncancelled(long id);

  /** False when the version moved on or the assignment is cancelled. */
  boolean changeDue(long id, long version, Instant dueAt);

  /** False when the version moved on or the assignment is already cancelled. */
  boolean cancel(long id, long version, Instant now);

  List<AssignmentProgress> progressOf(Collection<Long> assignmentIds);

  /** The student's progress rows among these assignments. */
  List<AssignmentProgress> progressOfStudent(long studentId, Collection<Long> assignmentIds);

  /** What the pinned revision of each assignment calls the lesson. */
  Map<Long, VideoAssignmentHeading> headingsOf(Collection<Long> assignmentIds);
}
