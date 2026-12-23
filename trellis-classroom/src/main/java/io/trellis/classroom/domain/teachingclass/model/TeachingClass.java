package io.trellis.classroom.domain.teachingclass.model;

import java.time.Instant;

/**
 * A class one teacher owns. Joining, invites and removals never change its version, so a student
 * joining never breaks a teacher's open edit; only edit, archive and restore do.
 */
public record TeachingClass(
    Long id,
    Long ownerId,
    String name,
    String description,
    Instant archivedAt,
    long version,
    Instant createdAt,
    Instant updatedAt) {
  public static final String AGGREGATE_TYPE = "TeachingClass";
  public static final long FIRST_VERSION = 1;

  public boolean isArchived() {
    return archivedAt != null;
  }

  public boolean isOwnedBy(final Long userId) {
    return ownerId.equals(userId);
  }

  public TeachingClass edit(final String newName, final String newDescription, final Instant now) {
    return new TeachingClass(
        id, ownerId, newName, newDescription, archivedAt, version + 1, createdAt, now);
  }

  public TeachingClass archive(final Instant now) {
    return new TeachingClass(id, ownerId, name, description, now, version + 1, createdAt, now);
  }

  public TeachingClass restore(final Instant now) {
    return new TeachingClass(id, ownerId, name, description, null, version + 1, createdAt, now);
  }
}
