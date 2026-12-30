package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.UserDisplayNames;
import io.trellis.learningcontent.api.security.CaptionSourcePermissions;
import io.trellis.learningcontent.application.video.mapper.CaptionSourceMapper;
import io.trellis.learningcontent.application.video.port.CaptionChangeRecord;
import io.trellis.learningcontent.application.video.port.CaptionSourceQueries;
import io.trellis.learningcontent.application.video.support.PolicyChangesRequest;
import io.trellis.learningcontent.application.video.view.CaptionChangeSetView;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Who changed what, newest first, with names rather than ids. */
@Service
@RequiredArgsConstructor
public class ListCaptionChangesUseCase {
  private final CaptionSourceQueries queries;
  private final UserDisplayNames names;

  @SecurityAudited(value = SecurityAction.CAPTION_SOURCE_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = CaptionSourcePermissions.MANAGE)
  @Transactional(readOnly = true)
  @Observed(name = "video.caption.source.changes")
  public CursorPage<CaptionChangeSetView> execute(
      final RequestContext ctx, final PolicyChangesRequest request) {
    final CursorPage<CaptionChangeRecord> page = queries.changes(request.after(), request.first());
    final Map<Long, String> authors =
        names.namesOf(
            page.items().stream()
                .map(CaptionChangeRecord::changedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

    // A null author is the system, and an empty map refuses a null key.
    return page.map(
        record ->
            CaptionSourceMapper.toCaptionChangeSetView(
                record, record.changedBy() == null ? null : authors.get(record.changedBy())));
  }
}
