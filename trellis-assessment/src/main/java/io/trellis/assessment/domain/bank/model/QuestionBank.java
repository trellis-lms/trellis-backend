package io.trellis.assessment.domain.bank.model;

import java.time.Instant;

/** A folder of one teacher's questions. Banks are archived, never deleted. */
public record QuestionBank(
    Long id,
    Long ownerId,
    String name,
    String subject,
    boolean isDefault,
    Instant archivedAt,
    long version,
    Instant createdAt,
    Instant updatedAt) {
  public static final String AGGREGATE_TYPE = "QuestionBank";
  public static final long FIRST_VERSION = 1;

  /** Name of the bank made for a teacher who saves a question or exam without having one. */
  public static final String DEFAULT_NAME = "Câu hỏi của tôi";

  public boolean isArchived() {
    return archivedAt != null;
  }

  public QuestionBank rename(final String newName, final String newSubject, final Instant now) {
    return new QuestionBank(
        id, ownerId, newName, newSubject, isDefault, archivedAt, version + 1, createdAt, now);
  }

  public QuestionBank archive(final Instant now) {
    return new QuestionBank(
        id, ownerId, name, subject, isDefault, now, version + 1, createdAt, now);
  }
}
