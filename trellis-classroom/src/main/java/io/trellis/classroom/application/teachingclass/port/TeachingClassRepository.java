package io.trellis.classroom.application.teachingclass.port;

import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import java.time.Instant;
import java.util.Optional;

/**
 * Lock order across the module: the class row first, then an invite or member row. Commands that
 * must not overlap an archive take the class row {@code FOR SHARE}; archive and restore take it
 * {@code FOR UPDATE}.
 */
public interface TeachingClassRepository {
  Optional<TeachingClass> findById(Long id);

  boolean existsById(Long id);

  /** Reads the class and holds it against archive and restore until the transaction ends. */
  Optional<TeachingClass> lockForShare(Long id);

  /** Reads the class and holds it against every other command until the transaction ends. */
  Optional<TeachingClass> lockForUpdate(Long id);

  TeachingClass create(Long ownerId, String name, String description, Instant now);

  /** Writes only if the stored version is the one before {@code next.version()}. */
  void update(TeachingClass next);
}
