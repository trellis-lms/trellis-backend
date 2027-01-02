package io.trellis.assessment.api.error;

import io.trellis.common.error.ErrorCategory;
import io.trellis.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;

/** Error codes of the Assessment module; part of the API contract (clients branch on them). */
@RequiredArgsConstructor
public enum AssessmentErrorCode implements ErrorCode {
  /** Missing, another teacher's, or not one the student may join: all answer the same. */
  LIVE_CHALLENGE_NOT_FOUND(ErrorCategory.NOT_FOUND, "Live challenge not found"),
  /** Missing, or another person's: both answer the same. */
  PRACTICE_SET_NOT_FOUND(ErrorCategory.NOT_FOUND, "Practice set not found"),
  PRACTICE_QUESTION_NOT_FOUND(ErrorCategory.NOT_FOUND, "Question not found"),
  /** Missing, another learner's, or not open to them yet: all answer the same. */
  MISTAKE_NOT_FOUND(ErrorCategory.NOT_FOUND, "Mistake not found"),
  REVIEW_GAME_NOT_FOUND(ErrorCategory.NOT_FOUND, "Review game not found"),
  REVIEW_GAME_QUESTION_NOT_FOUND(ErrorCategory.NOT_FOUND, "Review game question not found"),
  /** The client id of this answer already names a different answer. */
  MISTAKE_RETRY_CONFLICT(ErrorCategory.CONFLICT, "The retry id was used for another answer"),
  /** The client id of this run already names a different run. */
  PRACTICE_RUN_CONFLICT(ErrorCategory.CONFLICT, "The run id was used for another run"),
  /** Missing, or of a set that is not the caller's: both answer the same. */
  MOCK_EXAM_NOT_FOUND(ErrorCategory.NOT_FOUND, "Mock exam not found"),
  /** Handed in, or its time ran out. */
  MOCK_EXAM_CLOSED(ErrorCategory.CONFLICT, "The mock exam is over"),
  /** The client id of this start already names a different exam. */
  MOCK_EXAM_CONFLICT(ErrorCategory.CONFLICT, "The attempt id was used for another exam"),
  /** The settings leave no question to ask. */
  MOCK_EXAM_EMPTY(ErrorCategory.UNPROCESSABLE_ENTITY, "There is no question to ask"),
  /** A setting is outside its limits; the violations name each one. */
  LIVE_CHALLENGE_INVALID(ErrorCategory.UNPROCESSABLE_ENTITY, "The challenge is not valid"),
  LIVE_CHALLENGE_NO_QUESTION(
      ErrorCategory.UNPROCESSABLE_ENTITY, "The exam has no question a challenge can ask"),
  /** The class has a room that has not ended yet. */
  LIVE_CHALLENGE_CLASS_BUSY(ErrorCategory.CONFLICT, "The class already has a challenge"),
  /** Playing shows the answers; the request has to confirm it. */
  LIVE_CHALLENGE_EXAM_IN_USE(ErrorCategory.CONFLICT, "The exam is in a scheduled or open round"),
  /** A command of a live room could not be carried out; the snapshot after it says where it is. */
  LIVE_CHALLENGE_UNAVAILABLE(ErrorCategory.UNAVAILABLE, "Try again"),
  /** Every seat is taken. */
  LIVE_CHALLENGE_FULL(ErrorCategory.CONFLICT, "The room is full"),
  LIVE_CHALLENGE_OVER(ErrorCategory.CONFLICT, "The challenge has ended"),
  /** Another process has taken the room over, or it was ended from outside. */
  LIVE_CHALLENGE_TAKEN_OVER(ErrorCategory.CONFLICT, "The challenge changed elsewhere"),
  /** Missing, or owned by someone else: both answer the same, so existence is never confirmed. */
  QUESTION_BANK_NOT_FOUND(ErrorCategory.NOT_FOUND, "Question bank not found"),
  QUESTION_NOT_FOUND(ErrorCategory.NOT_FOUND, "Question not found"),
  QUESTION_SET_NOT_FOUND(ErrorCategory.NOT_FOUND, "Exam not found"),
  QUESTION_SET_NOTHING_TO_COPY(
      ErrorCategory.UNPROCESSABLE_ENTITY, "The exam already has these questions"),
  /**
   * The exam cannot be shared with that address. No account, an inactive one and the owner's own
   * all answer the same, so an address is never confirmed to exist.
   */
  QUESTION_SET_SHARE_REFUSED(
      ErrorCategory.UNPROCESSABLE_ENTITY, "The exam cannot be shared with this address"),
  QUESTION_SET_SHARE_LIMIT(
      ErrorCategory.UNPROCESSABLE_ENTITY, "The exam is shared with too many people"),
  QUESTION_SET_SHARE_NOT_FOUND(ErrorCategory.NOT_FOUND, "Share not found"),
  QUESTION_SET_REVISION_NOT_FOUND(ErrorCategory.NOT_FOUND, "Exam revision not found"),
  /** Missing, or another teacher's: both answer the same. */
  EXAM_ROUND_NOT_FOUND(ErrorCategory.NOT_FOUND, "Exam round not found"),
  /**
   * No exam behind the link, or the round never had one: unknown, replaced and switched-off codes
   * all answer the same.
   */
  EXAM_LINK_NOT_FOUND(ErrorCategory.NOT_FOUND, "Exam link not found"),
  /** What a guest typed about themselves; the violations name each field. */
  EXAM_GUEST_INVALID(ErrorCategory.UNPROCESSABLE_ENTITY, "The guest's details are not valid"),
  /** The round holds as many guests as one round may. */
  EXAM_GUEST_LIMIT_REACHED(ErrorCategory.CONFLICT, "The exam takes no more guests"),
  EXAM_GUEST_DETAILS_CLEARED(ErrorCategory.CONFLICT, "The guest's details were cleared"),
  EXAM_GUEST_ATTEMPT_RUNNING(ErrorCategory.CONFLICT, "The guest has an attempt running"),
  /** A setting is outside its limits; the violations name each one. */
  EXAM_ROUND_INVALID(ErrorCategory.UNPROCESSABLE_ENTITY, "The round's settings are not valid"),
  /** A student the round cannot reach: not in it, or removed from its classes. */
  EXAM_ROUND_PARTICIPANT_NOT_FOUND(ErrorCategory.NOT_FOUND, "Student is not in the round"),
  /** Restricting a restricted student, restoring or reminding one who is not. */
  EXAM_ROUND_PARTICIPANT_STATE(ErrorCategory.CONFLICT, "Not possible for this student"),
  EXAM_ROUND_CLASS_NOT_FOUND(ErrorCategory.NOT_FOUND, "Class not found"),
  EXAM_ROUND_CLASS_ARCHIVED(ErrorCategory.CONFLICT, "Class is archived"),
  EXAM_ROUND_NO_STUDENTS(ErrorCategory.UNPROCESSABLE_ENTITY, "Nobody would get the round"),
  /** A round for its link alone is scheduled or open only while the link is on. */
  EXAM_ROUND_NO_AUDIENCE(ErrorCategory.CONFLICT, "Nobody can reach the round"),
  EXAM_ROUND_STUDENT_UNKNOWN(
      ErrorCategory.UNPROCESSABLE_ENTITY, "A chosen student is in none of your classes"),
  /** The round's state does not allow the command. */
  EXAM_ROUND_STATE(ErrorCategory.CONFLICT, "Not possible in this state of the round"),
  /** Closing by hand while people are on the paper needs a confirmation. */
  EXAM_ROUND_ATTEMPTS_RUNNING(ErrorCategory.CONFLICT, "Students are still taking it"),
  EXAM_ROUND_IN_USE(ErrorCategory.CONFLICT, "Students are taking it"),
  /** A setting that the round's progress has fixed. */
  EXAM_ROUND_LOCKED(ErrorCategory.CONFLICT, "This can no longer be changed"),
  EXAM_ROUND_REASON_REQUIRED(ErrorCategory.UNPROCESSABLE_ENTITY, "A reason is required"),
  /** A scheduled round needs an opening time, and no round may be opened past its closing. */
  EXAM_ROUND_WINDOW_INVALID(ErrorCategory.UNPROCESSABLE_ENTITY, "The times do not fit"),
  /** Missing, or another student's: both answer the same. */
  ATTEMPT_NOT_FOUND(ErrorCategory.NOT_FOUND, "Attempt not found"),
  /** The teacher barred the student from the round. */
  ATTEMPT_NOT_ALLOWED(ErrorCategory.CONFLICT, "You may not take this exam"),
  ATTEMPT_LIMIT_REACHED(ErrorCategory.CONFLICT, "No attempt is left"),
  /** The time in which a new attempt could run has passed. */
  ATTEMPT_WINDOW_OVER(ErrorCategory.CONFLICT, "The time for this exam has passed"),
  /** The seat came through the round's link, which is off for new attempts. */
  ATTEMPT_LINK_CLOSED(ErrorCategory.CONFLICT, "The link is closed to new attempts"),
  /** A save or hand-in of a student the teacher barred; what was saved stays. */
  ATTEMPT_BLOCKED(ErrorCategory.CONFLICT, "Your paper is blocked"),
  /** The paper is handed in, so nothing more is saved. */
  ATTEMPT_OVER(ErrorCategory.CONFLICT, "The paper is handed in"),
  /** The paper is bound to another browser or login session. */
  EXAM_ATTEMPT_DEVICE_MISMATCH(
      ErrorCategory.CONFLICT, "This exam is being taken on another device or sign-in"),
  /** Another person's timed exam runs on this browser. */
  EXAM_DEVICE_IN_USE(ErrorCategory.CONFLICT, "Another exam is running on this device"),
  /** An untimed paper is bound to nothing, so there is nothing to recover. */
  EXAM_ATTEMPT_NOT_BOUND(ErrorCategory.CONFLICT, "This attempt is not tied to a device"),
  /** An answer or event that does not fit the paper; the violations name each one. */
  ATTEMPT_INVALID(ErrorCategory.UNPROCESSABLE_ENTITY, "The request does not fit the paper"),
  /** The exam shows more distinct pictures than one exam may hold. */
  EXAM_TOO_MANY_PICTURES(ErrorCategory.UNPROCESSABLE_ENTITY, "The exam has too many pictures"),
  /** The paper has a newer grade, or the student a newer paper, than the one the teacher saw. */
  EXAM_GRADE_STALE(ErrorCategory.CONFLICT, "The paper has changed"),
  /** A score, comment or chosen paper that does not fit; the violations name each one. */
  EXAM_GRADE_INVALID(ErrorCategory.UNPROCESSABLE_ENTITY, "The request does not fit the papers"),
  /** A chosen student has nothing that can be released; the response names them. */
  EXAM_RELEASE_REFUSED(ErrorCategory.UNPROCESSABLE_ENTITY, "Some results cannot be released"),
  /** A round with papers to mark or release is not archived; the response counts them. */
  EXAM_ROUND_PAPERS_WAITING(ErrorCategory.CONFLICT, "Papers are still waiting"),
  /** The content or the answer key breaks a rule of its question type. */
  QUESTION_BANK_ARCHIVED(ErrorCategory.CONFLICT, "Question bank is archived"),
  /** A range of the gradebook's filters is impossible. */
  GRADEBOOK_FILTER_INVALID(ErrorCategory.VALIDATION, "The filter is not valid"),
  /** More rows than one file may hold: the filters have to narrow them. */
  DEVICE_MONITOR_FILTER_INVALID(ErrorCategory.VALIDATION, "The filter is not valid"),
  GRADEBOOK_EXPORT_TOO_LARGE(ErrorCategory.UNPROCESSABLE_ENTITY, "Too many rows to download"),
  /** If-Match does not name the current version: someone else changed the resource. */
  ASSESSMENT_VERSION_MISMATCH(ErrorCategory.PRECONDITION_FAILED, "It was changed by someone else"),
  /** If-Match is not a version ETag of this API. */
  ASSESSMENT_INVALID_PRECONDITION(
      ErrorCategory.VALIDATION, "If-Match must be an ETag returned by this API"),
  /** The caller is not a user or service with an account, so there is nobody to own the content. */
  ASSESSMENT_OWNER_REQUIRED(ErrorCategory.FORBIDDEN, "Only a signed-in account can own content");

  private final ErrorCategory category;
  private final String title;

  @Override
  public String code() {
    return name();
  }

  @Override
  public ErrorCategory category() {
    return category;
  }

  @Override
  public String title() {
    return title;
  }
}
