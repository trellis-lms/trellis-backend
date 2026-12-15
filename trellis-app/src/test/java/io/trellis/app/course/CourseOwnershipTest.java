package io.trellis.app.course;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.TrellisException;
import io.trellis.learningcontent.application.course.usecase.authoring.CreateCourseUseCase;
import io.trellis.learningcontent.domain.course.model.CourseDetails;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;

@SecurityTestContext
@RequiredArgsConstructor
class CourseOwnershipTest {
  private static final String INSTRUCTOR_ROLE = "instructor";
  // No users row has this id, so the owner grant cannot be written.
  private static final long MISSING_USER_ID = Long.MAX_VALUE;

  private final CreateCourseUseCase createCourse;
  private final JdbcClient jdbc; // Counting rows has no repository API; this only reads.

  @Test
  void aFailingOwnerGrantLeavesNoCourse() {
    // Given
    val ctx = contextOf(String.valueOf(MISSING_USER_ID));
    val details = new CourseDetails("Orphan owner", "Created for a user that does not exist");

    // When
    assertThrows(TrellisException.class, () -> createCourse.execute(ctx, details));

    // Then
    assertEquals(0, coursesOwnedBy(MISSING_USER_ID));
  }

  private static RequestContext contextOf(final String actorId) {
    return IdentityFixtures.context()
        .withActor(Actor.user(actorId, Set.of(INSTRUCTOR_ROLE), Set.of()));
  }

  private int coursesOwnedBy(final long ownerId) {
    return jdbc.sql("SELECT count(*) FROM course WHERE owner_id = :owner")
        .param("owner", ownerId)
        .query(Integer.class)
        .single();
  }
}
