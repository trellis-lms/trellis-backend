package io.trellis.classroom.application.classpost.port;

import io.trellis.classroom.api.dto.ClassPostState;
import io.trellis.classroom.domain.classpost.model.ClassPost;
import java.time.Instant;
import java.util.Optional;

/** Lock order: the class row first, then the post row. */
public interface ClassPostRepository {
  Optional<ClassPost> findById(Long id);

  /** Which class a post is on, so the class can be locked before the post is read. */
  Optional<Long> classIdOf(Long id);

  /** Reads the post and holds it against every other command until the transaction ends. */
  Optional<ClassPost> lockForUpdate(Long id);

  /** A post in state {@code PUBLISHED} counts as published at {@code now}. */
  ClassPost create(
      Long classId, Long authorId, String title, String body, ClassPostState state, Instant now);

  /** Writes only if the stored version is the one before {@code next.version()}. */
  void update(ClassPost next);

  void delete(ClassPost post);

  /** Exact only while the caller holds the class row {@code FOR UPDATE}. */
  long countPinned(Long classId);
}
