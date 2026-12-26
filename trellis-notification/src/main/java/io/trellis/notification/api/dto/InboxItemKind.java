package io.trellis.notification.api.dto;

/** What happened to the person who owns an inbox item. */
public enum InboxItemKind {
  /** A student accepted an invite code; for the class's teacher. */
  STUDENT_JOINED,
  /** An exam round or a video assignment opened for a student. */
  ROUND_OPENED,
  /** The teacher reminded a student who still owes work; carries the teacher's note. */
  REMINDER,
  /** The teacher released a student's result. */
  RESULT_RELEASED,
  /**
   * A hand-in with something the teacher must grade by hand. The item stays after grading; the
   * grading producer marks it read then, so the unread count still means "papers waiting".
   */
  HAND_IN,
  /** The teacher published a post on a class; for its students. */
  CLASS_POST,
  /** The teacher opened a live challenge for a class; for its students. */
  LIVE_CHALLENGE_OPEN,
  /** The teacher moved the due date of a video assignment; for its students. */
  DUE_DATE_CHANGED,
  /** The teacher cancelled a video assignment; for the students who had it. */
  ASSIGNMENT_CANCELLED
}
