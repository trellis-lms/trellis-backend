package io.trellis.classroom.domain.classpost.model;

import io.trellis.classroom.api.dto.ClassPostState;
import java.time.Instant;

/** A teacher's post on one class. Its version moves with edits, publishing and pinning. */
public record ClassPost(
    Long id,
    Long classId,
    Long authorId,
    String title,
    String body,
    ClassPostState state,
    Instant pinnedAt,
    Instant publishedAt,
    Instant editedAt,
    long version,
    Instant createdAt,
    Instant updatedAt) {
  public static final String AGGREGATE_TYPE = "ClassPost";
  public static final long FIRST_VERSION = 1;
  public static final int MAX_PINNED_PER_CLASS = 3;

  public boolean isPublished() {
    return state == ClassPostState.PUBLISHED;
  }

  public boolean isPinned() {
    return pinnedAt != null;
  }

  public boolean reads(final String otherTitle, final String otherBody) {
    return title.equals(otherTitle) && body.equals(otherBody);
  }

  /** Only a published post is marked as edited: nobody has read a draft. */
  public ClassPost edit(final String newTitle, final String newBody, final Instant now) {
    return new ClassPost(
        id,
        classId,
        authorId,
        newTitle,
        newBody,
        state,
        pinnedAt,
        publishedAt,
        isPublished() ? now : null,
        version + 1,
        createdAt,
        now);
  }

  public ClassPost publish(final Instant now) {
    return new ClassPost(
        id,
        classId,
        authorId,
        title,
        body,
        ClassPostState.PUBLISHED,
        pinnedAt,
        now,
        editedAt,
        version + 1,
        createdAt,
        now);
  }

  public ClassPost pin(final Instant now) {
    return withPin(now, now);
  }

  public ClassPost unpin(final Instant now) {
    return withPin(null, now);
  }

  private ClassPost withPin(final Instant newPinnedAt, final Instant now) {
    return new ClassPost(
        id,
        classId,
        authorId,
        title,
        body,
        state,
        newPinnedAt,
        publishedAt,
        editedAt,
        version + 1,
        createdAt,
        now);
  }
}
