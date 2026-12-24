package io.trellis.assessment.web.rest.mapper;

import io.trellis.assessment.application.gradebook.usecase.GradebookQuery;
import io.trellis.assessment.application.gradebook.view.GradebookRowView;
import io.trellis.assessment.web.rest.dto.gradebook.GradebookExportRequest;
import io.trellis.assessment.web.rest.dto.gradebook.GradebookPage;
import io.trellis.common.page.CursorPage;

public final class GradebookResponseMapper {
  private GradebookResponseMapper() {}

  public static GradebookPage toGradebookPage(final CursorPage<GradebookRowView> page) {
    return new GradebookPage(page.items(), page.nextCursor(), page.hasNext());
  }

  public static GradebookQuery toQuery(final GradebookExportRequest request) {
    return new GradebookQuery(
        request.q(),
        request.classId(),
        request.roundId(),
        request.status(),
        request.minScore(),
        request.maxScore(),
        request.handedInFrom(),
        request.handedInTo());
  }
}
