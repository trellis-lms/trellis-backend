package io.trellis.assessment.application.gradebook.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.assessment.application.gradebook.port.GradebookFilter;
import io.trellis.assessment.application.gradebook.port.GradebookQueries;
import io.trellis.assessment.application.gradebook.port.GradebookRow;
import io.trellis.assessment.application.gradebook.support.GradebookScopes;
import io.trellis.assessment.application.gradebook.support.GradebookStudents;
import io.trellis.assessment.application.gradebook.view.GradebookExportView;
import io.trellis.assessment.application.round.support.RoundClock;
import io.trellis.assessment.application.support.Caller;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.UserDisplayNames;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hands the teacher every row of the filters for a file. The audit entry says which filters were
 * used and how many rows left, never a name or a score.
 */
@Service
@RequiredArgsConstructor
public class ExportGradebookUseCase {
  public static final int MAX_ROWS = 5_000;
  private static final String AUDIT_ACTION = "gradebook.exported";
  private static final String AGGREGATE_TYPE = "Gradebook";
  private static final String AUDIT_DETAIL = "rows=%d filters=%s";
  private static final String NAME_SEPARATOR = ",";

  private final GradebookQueries gradebookQueries;
  private final GradebookScopes scopes;
  private final UserDisplayNames displayNames;
  private final AuditRecorder auditRecorder;
  private final RoundClock clock;

  @SecurityAudited(value = SecurityAction.DATA_EXPORT, recordSuccess = false)
  @RequiresPermission(anyOf = AssessmentPermissions.EXAM_ROUND_READ)
  @Transactional
  @Observed(name = "gradebook.export")
  public GradebookExportView execute(final RequestContext ctx, final GradebookQuery query) {
    final Long ownerId = Caller.ownerId(ctx);
    final GradebookFilter filter = query.toFilter();
    final Instant now = clock.now();
    final GradebookStudents students = scopes.of(ownerId, query.q());
    if (gradebookQueries.figures(students.scope(), filter, now).rows() > MAX_ROWS) {
      throw AssessmentErrors.gradebookExportTooLarge(MAX_ROWS);
    }

    // Rows can arrive between the count and the read, so the read is bounded too.
    final CursorPage<GradebookRow> all =
        gradebookQueries.page(students.scope(), filter, null, MAX_ROWS, now);
    if (all.hasNext()) {
      throw AssessmentErrors.gradebookExportTooLarge(MAX_ROWS);
    }
    final List<GradebookRow> rows = all.items();
    auditRecorder.record(
        new AuditEntry(
            now,
            ctx,
            AUDIT_ACTION,
            AGGREGATE_TYPE,
            AUDIT_DETAIL.formatted(rows.size(), String.join(NAME_SEPARATOR, query.usedNames()))));
    return new GradebookExportView(
        displayNames.namesOf(List.of(ownerId)).getOrDefault(ownerId, ""),
        now,
        students.viewsOf(rows));
  }
}
