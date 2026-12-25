package io.trellis.assessment.application.round.validation;

import io.trellis.assessment.api.dto.RichDocument;
import io.trellis.assessment.api.dto.RichNode;
import io.trellis.assessment.api.dto.RoundAudience;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.domain.round.model.RoundSettings;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import java.util.List;
import org.springframework.stereotype.Component;

/** Every limit of a round's settings, reported together. */
@Component
public class RoundSettingsValidator implements CommandValidator<RoundCandidate> {
  static final int MAX_NAME = 160;
  static final int MAX_PAPER_HEADER = 200;
  static final int MAX_DURATION_MINUTES = 480;
  static final int MAX_ATTEMPTS = 20;
  static final int MAX_LEAVES = 10;
  static final int MAX_CLASSES = 100;
  static final int MAX_STUDENTS = 500;
  static final int MAX_DOCUMENT_TEXT = 20_000;
  private static final int POINT_DECIMALS = 2;

  /** The editor's node for an uploaded file, which a round cannot keep alive. */
  private static final String ASSET_NODE = "learningAsset";

  @Override
  public void validate(
      final RequestContext ctx, final RoundCandidate candidate, final Violations violations) {
    final RoundSettings settings = candidate.settings();
    checkName(settings, violations);
    checkAudience(settings, violations);
    checkWindow(settings, violations);
    checkRange(
        violations,
        AssessmentMessages.Fields.DURATION_MINUTES,
        settings.durationMinutes(),
        MAX_DURATION_MINUTES);
    checkRange(
        violations, AssessmentMessages.Fields.MAX_ATTEMPTS, settings.maxAttempts(), MAX_ATTEMPTS);
    checkRange(
        violations, AssessmentMessages.Fields.LEAVE_LIMIT, settings.leaveLimit(), MAX_LEAVES);
    violations.check(
        settings.threshold().signum() >= 0
            && settings.threshold().scale() <= POINT_DECIMALS
            && settings.threshold().compareTo(candidate.totalPoints()) <= 0,
        AssessmentMessages.Fields.THRESHOLD,
        AssessmentViolationCodes.RANGE,
        AssessmentMessages.THRESHOLD_OUT_OF_RANGE.formatted(AssessmentMessages.Fields.THRESHOLD));
    checkDocument(violations, AssessmentMessages.Fields.INSTRUCTIONS, settings.instructions());
    checkDocument(violations, AssessmentMessages.Fields.NOTICE, settings.notice());
  }

  private static void checkName(final RoundSettings settings, final Violations violations) {
    final String field = AssessmentMessages.Fields.NAME;
    violations.check(
        !settings.name().isEmpty(),
        field,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.FIELD_REQUIRED.formatted(field));
    checkLength(violations, field, settings.name(), MAX_NAME);
    violations.check(
        settings.name().lines().count() <= 1,
        field,
        AssessmentViolationCodes.SINGLE_LINE,
        AssessmentMessages.FIELD_SINGLE_LINE.formatted(field));
    checkLength(
        violations,
        AssessmentMessages.Fields.PAPER_HEADER,
        settings.paperHeader(),
        MAX_PAPER_HEADER);
  }

  private static void checkAudience(final RoundSettings settings, final Violations violations) {
    final boolean classes = settings.audience() == RoundAudience.CLASSES;
    checkCount(
        violations,
        AssessmentMessages.Fields.CLASS_IDS,
        settings.classIds(),
        classes ? 1 : 0,
        classes ? MAX_CLASSES : 0);
    final boolean students = settings.audience() == RoundAudience.STUDENTS;
    checkCount(
        violations,
        AssessmentMessages.Fields.STUDENT_IDS,
        settings.studentIds(),
        students ? 1 : 0,
        students ? MAX_STUDENTS : 0);
  }

  private static void checkWindow(final RoundSettings settings, final Violations violations) {
    violations.check(
        (settings.opensAt() == null) == (settings.closesAt() == null),
        AssessmentMessages.Fields.CLOSES_AT,
        AssessmentViolationCodes.WINDOW,
        AssessmentMessages.WINDOW_HALF);
    violations.check(
        settings.opensAt() == null
            || settings.closesAt() == null
            || settings.closesAt().isAfter(settings.opensAt()),
        AssessmentMessages.Fields.CLOSES_AT,
        AssessmentViolationCodes.WINDOW,
        AssessmentMessages.WINDOW_ORDER);
    violations.check(
        settings.dueAt() == null
            || (settings.closesAt() != null
                && !settings.dueAt().isAfter(settings.closesAt())
                && (settings.opensAt() == null || settings.dueAt().isAfter(settings.opensAt()))),
        AssessmentMessages.Fields.DUE_AT,
        AssessmentViolationCodes.WINDOW,
        AssessmentMessages.DUE_OUTSIDE_WINDOW);
  }

  private static void checkRange(
      final Violations violations, final String field, final Integer value, final int max) {
    violations.check(
        value == null || (value >= 1 && value <= max),
        field,
        AssessmentViolationCodes.RANGE,
        AssessmentMessages.NUMBER_OUT_OF_RANGE.formatted(field, 1, max));
  }

  private static void checkLength(
      final Violations violations, final String field, final String value, final int max) {
    violations.check(
        value == null || value.codePointCount(0, value.length()) <= max,
        field,
        AssessmentViolationCodes.TOO_LONG,
        AssessmentMessages.FIELD_TOO_LONG.formatted(field, max));
  }

  private static void checkCount(
      final Violations violations,
      final String field,
      final List<Long> ids,
      final int min,
      final int max) {
    violations.check(
        ids.size() >= min && ids.size() <= max,
        field,
        AssessmentViolationCodes.COUNT,
        AssessmentMessages.FIELD_COUNT_OUT_OF_RANGE.formatted(field, min, max));
  }

  private static void checkDocument(
      final Violations violations, final String field, final RichDocument document) {
    violations.check(
        RichDocument.DOCUMENT_TYPE.equals(document.type()) && allAllowed(document.content()),
        field,
        AssessmentViolationCodes.NOT_ALLOWED,
        AssessmentMessages.DOCUMENT_NOT_ALLOWED.formatted(field));
    violations.check(
        sizeOf(document.content()) <= MAX_DOCUMENT_TEXT,
        field,
        AssessmentViolationCodes.TOO_LONG,
        AssessmentMessages.FIELD_TOO_LONG.formatted(field, MAX_DOCUMENT_TEXT));
  }

  private static boolean allAllowed(final List<RichNode> nodes) {
    return nodes == null
        || nodes.stream()
            .allMatch(
                node ->
                    node != null
                        && node.type() != null
                        && !ASSET_NODE.equals(node.type())
                        && allAllowed(node.content()));
  }

  /** Characters the tree holds: node names, text and attribute values. */
  private static long sizeOf(final List<RichNode> nodes) {
    long size = 0;
    if (nodes != null) {
      for (final RichNode node : nodes) {
        if (node != null) {
          size +=
              lengthOf(node.type())
                  + lengthOf(node.text())
                  + lengthOf(node.attrs())
                  + lengthOf(node.marks())
                  + sizeOf(node.content());
        }
      }
    }
    return size;
  }

  private static long lengthOf(final Object part) {
    return part == null ? 0 : part.toString().length();
  }
}
