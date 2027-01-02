package io.trellis.assessment.api.error;

import io.trellis.assessment.api.dto.RoundState;
import io.trellis.common.error.ConflictException;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.error.TrellisException;
import io.trellis.common.error.ValidationException;
import io.trellis.common.validation.Violation;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Exceptions of the Assessment module, so every entry point reports the same code and wording. */
public final class AssessmentErrors {
  private static final String FIELDS_PROPERTY = "fields";
  private static final String RUNNING_PROPERTY = "running";
  private static final String STUDENT_IDS_PROPERTY = "studentIds";
  private static final String GUEST_IDS_PROPERTY = "guestIds";
  private static final String GUESTS_PROPERTY = "guests";

  private AssessmentErrors() {}

  public static NotFoundException bankNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.QUESTION_BANK_NOT_FOUND,
        AssessmentMessages.QUESTION_BANK_NOT_FOUND.formatted(id));
  }

  public static NotFoundException questionNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.QUESTION_NOT_FOUND,
        AssessmentMessages.QUESTION_NOT_FOUND.formatted(id));
  }

  public static NotFoundException practiceSetNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.PRACTICE_SET_NOT_FOUND,
        AssessmentMessages.PRACTICE_SET_NOT_FOUND.formatted(id));
  }

  public static NotFoundException practiceQuestionNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.PRACTICE_QUESTION_NOT_FOUND,
        AssessmentMessages.PRACTICE_QUESTION_NOT_FOUND.formatted(id));
  }

  public static NotFoundException mistakeNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.MISTAKE_NOT_FOUND, AssessmentMessages.MISTAKE_NOT_FOUND.formatted(id));
  }

  /** No released paper of the round can be played, whatever the reason. */
  public static NotFoundException reviewGameNotFound(final String roundId) {
    return new NotFoundException(
        AssessmentErrorCode.REVIEW_GAME_NOT_FOUND,
        AssessmentMessages.REVIEW_GAME_NOT_FOUND.formatted(roundId));
  }

  public static NotFoundException reviewGameQuestionNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.REVIEW_GAME_QUESTION_NOT_FOUND,
        AssessmentMessages.REVIEW_GAME_QUESTION_NOT_FOUND.formatted(id));
  }

  public static TrellisException mistakeRetryConflict(final String clientRetryId) {
    return new TrellisException(
        AssessmentErrorCode.MISTAKE_RETRY_CONFLICT,
        AssessmentMessages.MISTAKE_RETRY_CONFLICT.formatted(clientRetryId));
  }

  public static NotFoundException mockExamNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.MOCK_EXAM_NOT_FOUND,
        AssessmentMessages.MOCK_EXAM_NOT_FOUND.formatted(id));
  }

  public static TrellisException mockExamClosed(final String id) {
    return new TrellisException(
        AssessmentErrorCode.MOCK_EXAM_CLOSED, AssessmentMessages.MOCK_EXAM_CLOSED.formatted(id));
  }

  public static TrellisException mockExamConflict(final String clientAttemptId) {
    return new TrellisException(
        AssessmentErrorCode.MOCK_EXAM_CONFLICT,
        AssessmentMessages.MOCK_EXAM_CONFLICT.formatted(clientAttemptId));
  }

  public static TrellisException mockExamEmpty() {
    return new TrellisException(
        AssessmentErrorCode.MOCK_EXAM_EMPTY, AssessmentMessages.MOCK_EXAM_EMPTY);
  }

  public static TrellisException practiceRunConflict(final String clientRunId) {
    return new TrellisException(
        AssessmentErrorCode.PRACTICE_RUN_CONFLICT,
        AssessmentMessages.PRACTICE_RUN_CONFLICT.formatted(clientRunId));
  }

  public static NotFoundException questionSetNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.QUESTION_SET_NOT_FOUND,
        AssessmentMessages.QUESTION_SET_NOT_FOUND.formatted(id));
  }

  public static NotFoundException questionSetRevisionNotFound(final String id, final int number) {
    return new NotFoundException(
        AssessmentErrorCode.QUESTION_SET_REVISION_NOT_FOUND,
        AssessmentMessages.QUESTION_SET_REVISION_NOT_FOUND.formatted(number, id));
  }

  public static TrellisException questionSetShareRefused() {
    return new TrellisException(
        AssessmentErrorCode.QUESTION_SET_SHARE_REFUSED,
        AssessmentMessages.QUESTION_SET_SHARE_REFUSED);
  }

  public static TrellisException questionSetShareLimit(final int limit) {
    return new TrellisException(
        AssessmentErrorCode.QUESTION_SET_SHARE_LIMIT,
        AssessmentMessages.QUESTION_SET_SHARE_LIMIT.formatted(limit));
  }

  public static NotFoundException questionSetShareNotFound() {
    return new NotFoundException(
        AssessmentErrorCode.QUESTION_SET_SHARE_NOT_FOUND,
        AssessmentMessages.QUESTION_SET_SHARE_NOT_FOUND);
  }

  public static NotFoundException roundNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.EXAM_ROUND_NOT_FOUND,
        AssessmentMessages.EXAM_ROUND_NOT_FOUND.formatted(id));
  }

  /** The same for every link that leads nowhere, so a code is never confirmed to exist. */
  public static NotFoundException examLinkNotFound() {
    return new NotFoundException(
        AssessmentErrorCode.EXAM_LINK_NOT_FOUND, AssessmentMessages.EXAM_LINK_NOT_FOUND);
  }

  public static ValidationException guestInvalid(
      final String field, final String violation, final String message) {
    return new ValidationException(
        AssessmentErrorCode.EXAM_GUEST_INVALID, List.of(new Violation(field, violation, message)));
  }

  public static ConflictException guestLimitReached() {
    return new ConflictException(
        AssessmentErrorCode.EXAM_GUEST_LIMIT_REACHED, AssessmentMessages.EXAM_GUEST_LIMIT_REACHED);
  }

  public static ConflictException guestDetailsCleared() {
    return new ConflictException(
        AssessmentErrorCode.EXAM_GUEST_DETAILS_CLEARED, AssessmentMessages.GUEST_DETAILS_CLEARED);
  }

  public static ConflictException guestAttemptRunning(final String guestId) {
    return new ConflictException(
        AssessmentErrorCode.EXAM_GUEST_ATTEMPT_RUNNING,
        AssessmentMessages.GUEST_ATTEMPT_RUNNING.formatted(guestId));
  }

  public static NotFoundException roundClassNotFound(final String classId) {
    return new NotFoundException(
        AssessmentErrorCode.EXAM_ROUND_CLASS_NOT_FOUND,
        AssessmentMessages.ROUND_CLASS_NOT_FOUND.formatted(classId));
  }

  public static ConflictException roundClassArchived(final String classId) {
    return new ConflictException(
        AssessmentErrorCode.EXAM_ROUND_CLASS_ARCHIVED,
        AssessmentMessages.ROUND_CLASS_ARCHIVED.formatted(classId));
  }

  public static ValidationException roundWithoutStudents() {
    return invalidRound(
        AssessmentErrorCode.EXAM_ROUND_NO_STUDENTS,
        AssessmentMessages.Fields.CLASS_IDS,
        AssessmentViolationCodes.COUNT,
        AssessmentMessages.ROUND_WITHOUT_STUDENTS);
  }

  public static ConflictException roundNoAudience() {
    return new ConflictException(
        AssessmentErrorCode.EXAM_ROUND_NO_AUDIENCE, AssessmentMessages.ROUND_NO_AUDIENCE);
  }

  public static ValidationException roundStudentUnknown() {
    return invalidRound(
        AssessmentErrorCode.EXAM_ROUND_STUDENT_UNKNOWN,
        AssessmentMessages.Fields.STUDENT_IDS,
        AssessmentViolationCodes.UNKNOWN_ID,
        AssessmentMessages.ROUND_STUDENT_UNKNOWN);
  }

  public static ConflictException roundState(final String id, final RoundState state) {
    return new ConflictException(
        AssessmentErrorCode.EXAM_ROUND_STATE, AssessmentMessages.ROUND_STATE.formatted(id, state));
  }

  public static TrellisException roundAttemptsRunning(final String id, final int running) {
    return running(AssessmentErrorCode.EXAM_ROUND_ATTEMPTS_RUNNING, id, running);
  }

  public static TrellisException roundInUse(final String id, final int running) {
    return running(AssessmentErrorCode.EXAM_ROUND_IN_USE, id, running);
  }

  private static TrellisException running(
      final AssessmentErrorCode code, final String id, final int running) {
    return new TrellisException(
        code,
        AssessmentMessages.ROUND_ATTEMPTS_RUNNING.formatted(id, running),
        Map.of(RUNNING_PROPERTY, running),
        null);
  }

  public static TrellisException roundLocked(final String id, final List<String> fields) {
    return new TrellisException(
        AssessmentErrorCode.EXAM_ROUND_LOCKED,
        AssessmentMessages.ROUND_LOCKED.formatted(id),
        Map.of(FIELDS_PROPERTY, List.copyOf(fields)),
        null);
  }

  public static ValidationException roundReasonRequired(final int max) {
    return invalidRound(
        AssessmentErrorCode.EXAM_ROUND_REASON_REQUIRED,
        AssessmentMessages.Fields.REASON,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.REASON_REQUIRED.formatted(max));
  }

  public static NotFoundException roundParticipantNotFound(final String studentId) {
    return new NotFoundException(
        AssessmentErrorCode.EXAM_ROUND_PARTICIPANT_NOT_FOUND,
        AssessmentMessages.ROUND_PARTICIPANT_NOT_FOUND.formatted(studentId));
  }

  public static ConflictException roundParticipantState(final String studentId) {
    return new ConflictException(
        AssessmentErrorCode.EXAM_ROUND_PARTICIPANT_STATE,
        AssessmentMessages.ROUND_PARTICIPANT_STATE.formatted(studentId));
  }

  public static NotFoundException roundGuestNotFound(final String guestId) {
    return new NotFoundException(
        AssessmentErrorCode.EXAM_ROUND_PARTICIPANT_NOT_FOUND,
        AssessmentMessages.ROUND_GUEST_NOT_FOUND.formatted(guestId));
  }

  public static ConflictException roundGuestState(final String guestId) {
    return new ConflictException(
        AssessmentErrorCode.EXAM_ROUND_PARTICIPANT_STATE,
        AssessmentMessages.ROUND_GUEST_STATE.formatted(guestId));
  }

  public static ValidationException roundAliasInvalid(final int max) {
    return invalidRound(
        AssessmentErrorCode.EXAM_ROUND_INVALID,
        AssessmentMessages.Fields.ALIAS,
        AssessmentViolationCodes.TOO_LONG,
        AssessmentMessages.ALIAS_LENGTH.formatted(max));
  }

  public static ValidationException roundAliasTaken() {
    return invalidRound(
        AssessmentErrorCode.EXAM_ROUND_INVALID,
        AssessmentMessages.Fields.ALIAS,
        AssessmentViolationCodes.DUPLICATE,
        AssessmentMessages.ALIAS_TAKEN);
  }

  public static ValidationException roundReminderText(final int max) {
    return invalidRound(
        AssessmentErrorCode.EXAM_ROUND_INVALID,
        AssessmentMessages.Fields.TEXT,
        AssessmentViolationCodes.TOO_LONG,
        AssessmentMessages.REMINDER_TEXT.formatted(max));
  }

  public static ValidationException roundReminderGuests() {
    return invalidRound(
        AssessmentErrorCode.EXAM_ROUND_INVALID,
        AssessmentMessages.Fields.GUEST_IDS,
        AssessmentViolationCodes.NOT_ALLOWED,
        AssessmentMessages.REMINDER_GUESTS);
  }

  public static ValidationException roundReminderNobody() {
    return invalidRound(
        AssessmentErrorCode.EXAM_ROUND_INVALID,
        AssessmentMessages.Fields.STUDENT_IDS,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.REMINDER_NOBODY);
  }

  /** A command that needs a seat and names none. */
  public static ValidationException roundSeatsRequired() {
    return invalidRound(
        AssessmentErrorCode.EXAM_ROUND_INVALID,
        AssessmentMessages.Fields.STUDENT_IDS,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.FIELD_REQUIRED.formatted(AssessmentMessages.Fields.STUDENT_IDS));
  }

  public static ValidationException roundScheduleRequired() {
    return invalidRound(
        AssessmentErrorCode.EXAM_ROUND_WINDOW_INVALID,
        AssessmentMessages.Fields.OPENS_AT,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.FIELD_REQUIRED.formatted(AssessmentMessages.Fields.OPENS_AT));
  }

  public static ValidationException roundWindowPassed() {
    return invalidRound(
        AssessmentErrorCode.EXAM_ROUND_WINDOW_INVALID,
        AssessmentMessages.Fields.CLOSES_AT,
        AssessmentViolationCodes.WINDOW,
        AssessmentMessages.WINDOW_PASSED);
  }

  private static ValidationException invalidRound(
      final AssessmentErrorCode code,
      final String field,
      final String violation,
      final String message) {
    return new ValidationException(code, List.of(new Violation(field, violation, message)));
  }

  public static NotFoundException attemptNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.ATTEMPT_NOT_FOUND, AssessmentMessages.ATTEMPT_NOT_FOUND.formatted(id));
  }

  public static AttemptRefusedException attemptNotAllowed(final String roundId) {
    return new AttemptRefusedException(
        AssessmentErrorCode.ATTEMPT_NOT_ALLOWED,
        AssessmentMessages.ATTEMPT_NOT_ALLOWED.formatted(roundId));
  }

  public static AttemptRefusedException attemptLimitReached(final String roundId) {
    return new AttemptRefusedException(
        AssessmentErrorCode.ATTEMPT_LIMIT_REACHED,
        AssessmentMessages.ATTEMPT_LIMIT_REACHED.formatted(roundId));
  }

  public static AttemptRefusedException attemptLinkClosed(final String roundId) {
    return new AttemptRefusedException(
        AssessmentErrorCode.ATTEMPT_LINK_CLOSED,
        AssessmentMessages.ATTEMPT_LINK_CLOSED.formatted(roundId));
  }

  public static AttemptRefusedException attemptWindowOver(final String roundId) {
    return new AttemptRefusedException(
        AssessmentErrorCode.ATTEMPT_WINDOW_OVER,
        AssessmentMessages.ATTEMPT_WINDOW_OVER.formatted(roundId));
  }

  public static AttemptRefusedException attemptBlocked(final String id) {
    return new AttemptRefusedException(
        AssessmentErrorCode.ATTEMPT_BLOCKED, AssessmentMessages.ATTEMPT_BLOCKED.formatted(id));
  }

  public static AttemptRefusedException attemptOver(final String id) {
    return new AttemptRefusedException(
        AssessmentErrorCode.ATTEMPT_OVER, AssessmentMessages.ATTEMPT_OVER.formatted(id));
  }

  public static AttemptRefusedException attemptDeviceMismatch(final String id) {
    return new AttemptRefusedException(
        AssessmentErrorCode.EXAM_ATTEMPT_DEVICE_MISMATCH,
        AssessmentMessages.ATTEMPT_DEVICE_MISMATCH.formatted(id));
  }

  public static AttemptRefusedException deviceInUse() {
    return new AttemptRefusedException(
        AssessmentErrorCode.EXAM_DEVICE_IN_USE, AssessmentMessages.DEVICE_IN_USE);
  }

  public static ConflictException attemptNotBound(final String id) {
    return new ConflictException(
        AssessmentErrorCode.EXAM_ATTEMPT_NOT_BOUND,
        AssessmentMessages.ATTEMPT_NOT_BOUND.formatted(id));
  }

  public static ValidationException attemptInvalid(
      final String field, final String violation, final String message) {
    return new ValidationException(
        AssessmentErrorCode.ATTEMPT_INVALID, List.of(new Violation(field, violation, message)));
  }

  public static TrellisException gradeStale(
      final List<String> studentIds, final List<String> guestIds) {
    return new TrellisException(
        AssessmentErrorCode.EXAM_GRADE_STALE,
        AssessmentMessages.GRADE_STALE,
        Map.of(
            STUDENT_IDS_PROPERTY,
            List.copyOf(studentIds),
            GUEST_IDS_PROPERTY,
            List.copyOf(guestIds)),
        null);
  }

  /**
   * @param studentIds the refused students by why, under the names the response uses
   * @param guestIds the refused guests in the same shape
   */
  public static TrellisException releaseRefused(
      final Map<String, List<String>> studentIds, final Map<String, List<String>> guestIds) {
    final Map<String, Object> properties = new HashMap<>(studentIds);
    properties.put(GUESTS_PROPERTY, Map.copyOf(guestIds));
    return new TrellisException(
        AssessmentErrorCode.EXAM_RELEASE_REFUSED,
        AssessmentMessages.RELEASE_REFUSED,
        Map.copyOf(properties),
        null);
  }

  public static TrellisException roundPapersWaiting(
      final String id, final int toMark, final int toRelease) {
    return new TrellisException(
        AssessmentErrorCode.EXAM_ROUND_PAPERS_WAITING,
        AssessmentMessages.ROUND_PAPERS_WAITING.formatted(id, toMark, toRelease),
        Map.of("toMark", toMark, "toRelease", toRelease),
        null);
  }

  public static ValidationException gradeInvalid(final List<Violation> violations) {
    return new ValidationException(AssessmentErrorCode.EXAM_GRADE_INVALID, violations);
  }

  public static ValidationException nothingToCopy() {
    return new ValidationException(
        AssessmentErrorCode.QUESTION_SET_NOTHING_TO_COPY,
        List.of(
            new Violation(
                AssessmentMessages.Fields.QUESTION_REVISION_IDS,
                AssessmentViolationCodes.DUPLICATE,
                AssessmentMessages.NOTHING_TO_COPY)));
  }

  public static ValidationException tooManyPictures(final int count, final int max) {
    return new ValidationException(
        AssessmentErrorCode.EXAM_TOO_MANY_PICTURES,
        List.of(
            new Violation(
                AssessmentMessages.Fields.PICTURES,
                AssessmentViolationCodes.COUNT,
                AssessmentMessages.TOO_MANY_PICTURES.formatted(count, max))));
  }

  public static ConflictException bankArchived(final String id) {
    return new ConflictException(
        AssessmentErrorCode.QUESTION_BANK_ARCHIVED,
        AssessmentMessages.QUESTION_BANK_ARCHIVED.formatted(id));
  }

  public static TrellisException versionMismatch(
      final String id, final long currentVersion, final long expectedVersion) {
    return new TrellisException(
        AssessmentErrorCode.ASSESSMENT_VERSION_MISMATCH,
        AssessmentMessages.VERSION_CONFLICT.formatted(id, currentVersion, expectedVersion));
  }

  public static ValidationException gradebookScoreRange() {
    return new ValidationException(
        AssessmentErrorCode.GRADEBOOK_FILTER_INVALID,
        List.of(
            new Violation(
                AssessmentMessages.Fields.MIN_SCORE,
                AssessmentViolationCodes.RANGE,
                AssessmentMessages.GRADEBOOK_SCORE_RANGE)));
  }

  public static ValidationException deviceMonitorTimeRange() {
    return new ValidationException(
        AssessmentErrorCode.DEVICE_MONITOR_FILTER_INVALID,
        List.of(
            new Violation(
                AssessmentMessages.Fields.FROM,
                AssessmentViolationCodes.RANGE,
                AssessmentMessages.DEVICE_MONITOR_TIME_RANGE)));
  }

  public static ValidationException gradebookTimeRange() {
    return new ValidationException(
        AssessmentErrorCode.GRADEBOOK_FILTER_INVALID,
        List.of(
            new Violation(
                AssessmentMessages.Fields.HANDED_IN_FROM,
                AssessmentViolationCodes.RANGE,
                AssessmentMessages.GRADEBOOK_TIME_RANGE)));
  }

  public static TrellisException gradebookExportTooLarge(final int max) {
    return new TrellisException(
        AssessmentErrorCode.GRADEBOOK_EXPORT_TOO_LARGE,
        AssessmentMessages.GRADEBOOK_EXPORT_TOO_LARGE.formatted(max));
  }

  public static TrellisException ownerRequired() {
    return new TrellisException(
        AssessmentErrorCode.ASSESSMENT_OWNER_REQUIRED, AssessmentMessages.OWNER_REQUIRED);
  }

  public static NotFoundException liveChallengeNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.LIVE_CHALLENGE_NOT_FOUND,
        AssessmentMessages.LIVE_CHALLENGE_NOT_FOUND.formatted(id));
  }

  public static ValidationException liveSecondsOutOfRange(final int min, final int max) {
    return new ValidationException(
        AssessmentErrorCode.LIVE_CHALLENGE_INVALID,
        List.of(
            new Violation(
                AssessmentMessages.Fields.SECONDS_PER_QUESTION,
                AssessmentViolationCodes.RANGE,
                AssessmentMessages.NUMBER_OUT_OF_RANGE.formatted(
                    AssessmentMessages.Fields.SECONDS_PER_QUESTION, min, max))));
  }

  public static ValidationException liveWithoutQuestion() {
    return new ValidationException(
        AssessmentErrorCode.LIVE_CHALLENGE_NO_QUESTION,
        List.of(
            new Violation(
                AssessmentMessages.Fields.QUESTIONS,
                AssessmentViolationCodes.COUNT,
                AssessmentMessages.LIVE_CHALLENGE_NO_QUESTION)));
  }

  public static ConflictException liveClassBusy(final String classId) {
    return new ConflictException(
        AssessmentErrorCode.LIVE_CHALLENGE_CLASS_BUSY,
        AssessmentMessages.LIVE_CHALLENGE_CLASS_BUSY.formatted(classId));
  }

  public static ConflictException liveExamInUse(final String questionSetId) {
    return new ConflictException(
        AssessmentErrorCode.LIVE_CHALLENGE_EXAM_IN_USE,
        AssessmentMessages.LIVE_CHALLENGE_EXAM_IN_USE.formatted(questionSetId));
  }

  public static ConflictException liveFull(final String id, final int seats) {
    return new ConflictException(
        AssessmentErrorCode.LIVE_CHALLENGE_FULL,
        AssessmentMessages.LIVE_CHALLENGE_FULL.formatted(id, seats));
  }

  public static ConflictException liveOver(final String id) {
    return new ConflictException(
        AssessmentErrorCode.LIVE_CHALLENGE_OVER,
        AssessmentMessages.LIVE_CHALLENGE_OVER.formatted(id));
  }

  public static LiveRoomLostException liveRoomLost(final Long id) {
    return new LiveRoomLostException(
        AssessmentErrorCode.LIVE_CHALLENGE_TAKEN_OVER,
        AssessmentMessages.LIVE_CHALLENGE_TAKEN_OVER.formatted(id));
  }
}
