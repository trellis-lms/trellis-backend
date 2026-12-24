package io.trellis.classroom.api.error;

import io.trellis.common.error.ErrorCategory;
import io.trellis.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;

/** Error codes of the Classroom module; part of the API contract (clients branch on them). */
@RequiredArgsConstructor
public enum ClassroomErrorCode implements ErrorCode {
  /** Missing, or taught by someone else: both answer the same, so existence is never confirmed. */
  CLASS_NOT_FOUND(ErrorCategory.NOT_FOUND, "Class not found"),
  /**
   * Every code that cannot be used answers this, whatever the reason (unknown, used, expired,
   * revoked, archived class, own class), so a code never reveals that a class exists.
   */
  CLASS_INVITE_NOT_FOUND(ErrorCategory.NOT_FOUND, "This code cannot be used"),
  CLASS_MEMBER_NOT_FOUND(ErrorCategory.NOT_FOUND, "Student is not in this class"),
  /** The code was used, revoked or has expired: only a pending one can be revoked. */
  CLASS_INVITE_NOT_PENDING(ErrorCategory.CONFLICT, "Invite code is no longer pending"),
  /** An archived class is read-only until it is restored. */
  CLASS_ARCHIVED(ErrorCategory.CONFLICT, "Class is archived"),
  CLASS_NOT_ARCHIVED(ErrorCategory.CONFLICT, "Class is not archived"),
  /** Open work given to the class keeps it from being archived; the body lists it. */
  CLASS_ARCHIVE_BLOCKED(ErrorCategory.CONFLICT, "Class still has open work"),
  /** If-Match does not name the current version: someone else changed the class or post. */
  CLASS_VERSION_MISMATCH(ErrorCategory.PRECONDITION_FAILED, "It was changed by someone else"),
  /** If-Match is not a version ETag of this API. */
  CLASS_INVALID_PRECONDITION(
      ErrorCategory.VALIDATION, "If-Match must be an ETag returned by this API"),
  /** Missing, someone else's, or a draft asked for by a student: all answer the same. */
  CLASS_POST_NOT_FOUND(ErrorCategory.NOT_FOUND, "Post not found"),
  CLASS_POST_ALREADY_PUBLISHED(ErrorCategory.CONFLICT, "Post is already published"),
  /** Only a published post can be pinned. */
  CLASS_POST_NOT_PUBLISHED(ErrorCategory.CONFLICT, "Post is not published"),
  CLASS_POST_PIN_LIMIT(ErrorCategory.CONFLICT, "The class has no room for another pinned post"),
  /** The caller is not a user with an account, so there is nobody to own or join a class. */
  CLASS_ACCOUNT_REQUIRED(ErrorCategory.FORBIDDEN, "Only a signed-in account can do this");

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
