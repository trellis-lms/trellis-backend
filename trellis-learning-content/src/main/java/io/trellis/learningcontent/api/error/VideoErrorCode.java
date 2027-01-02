package io.trellis.learningcontent.api.error;

import io.trellis.common.error.ErrorCategory;
import io.trellis.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;

/** Error codes of the video feature; part of the API contract (clients branch on them). */
@RequiredArgsConstructor
public enum VideoErrorCode implements ErrorCode {
  /** Video study requires a signed-in user account (service or anonymous actors cannot study). */
  VIDEO_LEARNER_REQUIRED(
      ErrorCategory.FORBIDDEN, "A signed-in user account is required for video study"),
  /**
   * A typed exercise names no sentence the server holds: no transcript line with those times, or no
   * transcript at all.
   */
  PRACTICE_SENTENCE_UNKNOWN(
      ErrorCategory.UNPROCESSABLE_ENTITY, "The practised sentence is not known to the server"),
  /** Unknown id, or an id that is not a decimal Long (both answer the same). */
  VIDEO_TRANSCRIPT_NOT_FOUND(ErrorCategory.NOT_FOUND, "Video transcript not found"),
  /** No stored translation of the transcript into the asked language. */
  VIDEO_TRANSLATION_NOT_FOUND(ErrorCategory.NOT_FOUND, "Video transcript translation not found"),
  /** No server translation was requested for the transcript and language. */
  VIDEO_TRANSLATION_REQUEST_NOT_FOUND(
      ErrorCategory.NOT_FOUND, "Video transcript translation request not found"),
  /** No readings were requested for the transcript. */
  VIDEO_TRANSCRIPT_READINGS_NOT_FOUND(
      ErrorCategory.NOT_FOUND, "Video transcript readings not found"),
  /** The captions are neither Japanese nor Simplified Chinese. */
  VIDEO_TRANSCRIPT_READINGS_LANGUAGE_UNSUPPORTED(
      ErrorCategory.UNPROCESSABLE_ENTITY, "Readings are not offered for this language"),
  /** Translations are only accepted for a ready transcript. */
  VIDEO_TRANSCRIPT_NOT_READY(ErrorCategory.CONFLICT, "Video transcript is not ready"),
  /** The result answers an earlier request than the one now pending or answered. */
  VIDEO_TRANSCRIPT_RESULT_STALE(
      ErrorCategory.CONFLICT, "Video transcript was requested again since this attempt"),
  /** The person has had as many new transcripts queued today as one person may. */
  VIDEO_TRANSCRIPT_DAILY_LIMIT(
      ErrorCategory.RATE_LIMITED, "Daily limit of new video transcripts reached"),
  /** The person has had as many translations queued today as one person may. */
  VIDEO_TRANSLATION_DAILY_LIMIT(ErrorCategory.RATE_LIMITED, "Daily limit of translations reached"),
  /** The platform has queued as many translations today as it may. */
  VIDEO_TRANSLATION_PLATFORM_LIMIT(
      ErrorCategory.RATE_LIMITED, "Daily limit of translations of this platform reached"),
  /** No route of the translation policy lets a browser ask the server. */
  VIDEO_TRANSLATION_SERVER_OFF(
      ErrorCategory.FORBIDDEN, "Translation by the server is switched off"),
  /** The translation policy keeps browser translations to their own browser. */
  VIDEO_TRANSLATION_SHARING_OFF(
      ErrorCategory.FORBIDDEN, "Sharing browser translations is switched off"),
  /** The transcript is longer than what is sent to a translation provider. */
  VIDEO_TRANSLATION_TOO_LONG(
      ErrorCategory.UNPROCESSABLE_ENTITY, "Video transcript is too long to translate"),
  /** No language model is turned on with a usable key, so no word can be explained. */
  VIDEO_WORD_MEANING_UNAVAILABLE(ErrorCategory.UNAVAILABLE, "Word meanings are not available"),
  /** Every provider asked was over its limit, overloaded, unreachable or answered nonsense. */
  VIDEO_WORD_MEANING_FAILED(ErrorCategory.UNAVAILABLE, "The word could not be explained right now"),
  /** Another admin saved first; the problem carries what is stored now. */
  TRANSLATION_PROVIDER_CONFLICT(
      ErrorCategory.CONFLICT, "Translation providers were changed by someone else"),
  /** A test needs a saved key. */
  TRANSLATION_PROVIDER_KEY_MISSING(ErrorCategory.NOT_FOUND, "No key is saved for this provider"),
  /** If-Match is not a settings ETag of this API. */
  TRANSLATION_PROVIDER_INVALID_PRECONDITION(
      ErrorCategory.VALIDATION, "If-Match must be an ETag returned by this API"),
  /** The requested change is not allowed from the current status. */
  VIDEO_TRANSCRIPT_INVALID_TRANSITION(
      ErrorCategory.CONFLICT, "Video transcript status does not allow this change"),
  /** Not in the caller's library: unknown, removed, malformed or another learner's (all alike). */
  VIDEO_LIBRARY_ENTRY_NOT_FOUND(ErrorCategory.NOT_FOUND, "Video is not in the library"),
  /** Unknown note, or one that belongs to another learner (both answer the same). */
  VIDEO_NOTE_NOT_FOUND(ErrorCategory.NOT_FOUND, "Video note not found"),
  /** If-Match does not name the current version: the note was changed elsewhere. */
  VIDEO_NOTE_VERSION_MISMATCH(
      ErrorCategory.PRECONDITION_FAILED, "Video note was changed by someone else"),
  /** If-Match is not a version ETag of this API. */
  /** No video with a stored transcript has this id. */
  VIDEO_PUBLIC_NOT_FOUND(ErrorCategory.NOT_FOUND, "Public video not found"),
  VIDEO_PUBLIC_SORT_RUNNING(ErrorCategory.CONFLICT, "The video is still being sorted"),
  VIDEO_NOTE_INVALID_PRECONDITION(
      ErrorCategory.VALIDATION, "If-Match must be an ETag returned by this API"),
  /** Another admin saved first; the problem carries what is stored now. */
  CAPTION_POLICY_CONFLICT(ErrorCategory.CONFLICT, "Caption sources were changed by someone else"),
  CAPTION_RESERVATION_KEY_REUSED(ErrorCategory.CONFLICT, "Caption call key was already used"),
  CAPTION_RESERVATION_NOT_FOUND(ErrorCategory.NOT_FOUND, "Caption call reservation not found"),
  CAPTION_USAGE_PERIOD_UNSUPPORTED(ErrorCategory.VALIDATION, "Usage covers 7 or 30 days"),
  /** If-Match is not a policy ETag of this API. */
  CAPTION_INVALID_PRECONDITION(
      ErrorCategory.VALIDATION, "If-Match must be an ETag returned by this API");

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
