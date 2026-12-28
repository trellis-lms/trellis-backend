package io.trellis.app.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.classroom.api.security.ClassroomPermissions;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.learningcontent.api.security.CoursePermissions;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.notification.api.security.NotificationPermissions;
import io.trellis.platform.media.api.MediaPermissions;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import lombok.val;
import org.junit.jupiter.api.Test;

/**
 * A refused administrative or security-sensitive call must leave a security event, so the method
 * that asks for such a permission must be {@link SecurityAudited}.
 */
class SecurityAuditInventoryTest {
  /**
   * What learners and teachers hold for their everyday work: their 403 and 404 answers stay out of
   * the security events. Every permission not named here is sensitive, a new one included.
   */
  private static final Set<String> EVERYDAY =
      Set.of(
          AssessmentPermissions.ASSIGNMENT_READ,
          AssessmentPermissions.ATTEMPT_TAKE,
          AssessmentPermissions.EXAM_DEVICE_READ,
          AssessmentPermissions.EXAM_ROUND_MANAGE,
          AssessmentPermissions.EXAM_ROUND_READ,
          AssessmentPermissions.LIVE_CHALLENGE_MANAGE,
          AssessmentPermissions.LIVE_CHALLENGE_PLAY,
          AssessmentPermissions.LIVE_CHALLENGE_READ,
          AssessmentPermissions.MISTAKE_USE,
          AssessmentPermissions.PRACTICE_SET_USE,
          AssessmentPermissions.QUESTION_SET_MANAGE,
          AssessmentPermissions.QUESTION_SET_READ,
          AssessmentPermissions.QUESTION_SET_VIEW,
          AssessmentPermissions.REVIEW_GAME_USE,
          ClassroomPermissions.CLASS_JOIN,
          ClassroomPermissions.CLASS_MANAGE,
          ClassroomPermissions.CLASS_READ,
          CoursePermissions.CREATE,
          MediaPermissions.READ,
          MediaPermissions.UPLOAD,
          NotificationPermissions.INBOX_USE,
          VideoLessonPermissions.MANAGE,
          VideoLessonPermissions.READ,
          VideoPermissions.STUDY);

  /** Taking records out as a file is sensitive whoever may do it. */
  private static final String EXPORT_PREFIX = "Export";

  private static final JavaClasses CLASSES =
      new ClassFileImporter()
          .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
          .importPackages("io.trellis");

  @Test
  void everySensitiveCallRecordsItsRefusals() {
    // Given
    val sensitive =
        CLASSES.stream()
            .flatMap(type -> type.getMethods().stream())
            .filter(method -> method.isAnnotatedWith(RequiresPermission.class))
            .filter(SecurityAuditInventoryTest::sensitive)
            .toList();

    // When
    final List<String> silent =
        sensitive.stream()
            .filter(method -> !method.isAnnotatedWith(SecurityAudited.class))
            .map(JavaMethod::getFullName)
            .sorted()
            .toList();

    // Then: a scan that found nothing would pass for the wrong reason.
    assertTrue(
        sensitive.stream().anyMatch(method -> allows(method, PublicVideoPermissions.MODERATE)));
    assertEquals(List.of(), silent);
  }

  private static boolean sensitive(final JavaMethod method) {
    return method.getOwner().getSimpleName().startsWith(EXPORT_PREFIX)
        || permissions(method).noneMatch(EVERYDAY::contains);
  }

  private static boolean allows(final JavaMethod method, final String permission) {
    return permissions(method).anyMatch(permission::equals);
  }

  private static Stream<String> permissions(final JavaMethod method) {
    final RequiresPermission required = method.getAnnotationOfType(RequiresPermission.class);
    return Stream.concat(Stream.of(required.anyOf()), Stream.of(required.allOf()));
  }
}
