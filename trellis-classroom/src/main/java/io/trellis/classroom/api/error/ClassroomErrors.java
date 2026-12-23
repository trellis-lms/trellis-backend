package io.trellis.classroom.api.error;

import io.trellis.classroom.api.ClassArchiveBlocker;
import io.trellis.common.error.ConflictException;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.error.TrellisException;
import java.util.List;
import java.util.Map;

/** Exceptions of the Classroom module, so every entry point reports the same code and wording. */
public final class ClassroomErrors {
  /** Problem member listing what blocks an archive. */
  public static final String BLOCKERS_PROPERTY = "blockers";

  private ClassroomErrors() {}

  public static NotFoundException classNotFound(final String id) {
    return new NotFoundException(
        ClassroomErrorCode.CLASS_NOT_FOUND, ClassroomMessages.CLASS_NOT_FOUND.formatted(id));
  }

  public static NotFoundException inviteNotFound() {
    return new NotFoundException(
        ClassroomErrorCode.CLASS_INVITE_NOT_FOUND, ClassroomMessages.INVITE_NOT_FOUND);
  }

  public static NotFoundException memberNotFound(final String classId, final String studentId) {
    return new NotFoundException(
        ClassroomErrorCode.CLASS_MEMBER_NOT_FOUND,
        ClassroomMessages.MEMBER_NOT_FOUND.formatted(studentId, classId));
  }

  public static ConflictException inviteNotPending(final String classId, final String inviteId) {
    return new ConflictException(
        ClassroomErrorCode.CLASS_INVITE_NOT_PENDING,
        ClassroomMessages.INVITE_NOT_PENDING.formatted(inviteId, classId));
  }

  public static ConflictException classArchived(final String id) {
    return new ConflictException(
        ClassroomErrorCode.CLASS_ARCHIVED, ClassroomMessages.CLASS_ARCHIVED.formatted(id));
  }

  public static ConflictException classNotArchived(final String id) {
    return new ConflictException(
        ClassroomErrorCode.CLASS_NOT_ARCHIVED, ClassroomMessages.CLASS_NOT_ARCHIVED.formatted(id));
  }

  public static TrellisException archiveBlocked(
      final String id, final List<ClassArchiveBlocker> blockers) {
    return new TrellisException(
        ClassroomErrorCode.CLASS_ARCHIVE_BLOCKED,
        ClassroomMessages.ARCHIVE_BLOCKED.formatted(id, blockers.size()),
        Map.of(BLOCKERS_PROPERTY, List.copyOf(blockers)),
        null);
  }

  public static TrellisException versionMismatch(
      final String id, final long currentVersion, final long expectedVersion) {
    return new TrellisException(
        ClassroomErrorCode.CLASS_VERSION_MISMATCH,
        ClassroomMessages.VERSION_CONFLICT.formatted(id, currentVersion, expectedVersion));
  }

  public static TrellisException accountRequired() {
    return new TrellisException(
        ClassroomErrorCode.CLASS_ACCOUNT_REQUIRED, ClassroomMessages.ACCOUNT_REQUIRED);
  }
}
