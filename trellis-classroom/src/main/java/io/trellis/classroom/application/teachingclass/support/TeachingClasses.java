package io.trellis.classroom.application.teachingclass.support;

import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.classroom.application.support.Caller;
import io.trellis.classroom.application.teachingclass.port.TeachingClassRepository;
import io.trellis.classroom.domain.teachingclass.model.TeachingClass;
import io.trellis.common.context.RequestContext;
import java.util.Optional;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Finds the caller's own class. Another teacher's class and a missing one answer the same 404, so
 * an id never confirms that a class exists.
 */
@Service
@RequiredArgsConstructor
public class TeachingClasses {
  private final TeachingClassRepository classRepository;

  public TeachingClass requireOwned(final RequestContext ctx, final String id) {
    return requireOwned(ctx, id, classRepository::findById);
  }

  /** Holds the class against archive and restore until the transaction ends. */
  public TeachingClass requireOwnedForShare(final RequestContext ctx, final String id) {
    return requireOwned(ctx, id, classRepository::lockForShare);
  }

  public TeachingClass requireOwnedForUpdate(final RequestContext ctx, final String id) {
    return requireOwned(ctx, id, classRepository::lockForUpdate);
  }

  /** Same as {@link #requireOwnedForShare}, and refused while the class is archived. */
  public TeachingClass requireActiveForShare(final RequestContext ctx, final String id) {
    final TeachingClass teachingClass = requireOwnedForShare(ctx, id);
    if (teachingClass.isArchived()) {
      throw ClassroomErrors.classArchived(id);
    }
    return teachingClass;
  }

  private static TeachingClass requireOwned(
      final RequestContext ctx,
      final String id,
      final Function<Long, Optional<TeachingClass>> loader) {
    final Long ownerId = Caller.userId(ctx);
    return Caller.parseId(id)
        .flatMap(loader)
        .filter(teachingClass -> teachingClass.isOwnedBy(ownerId))
        .orElseThrow(() -> ClassroomErrors.classNotFound(id));
  }
}
