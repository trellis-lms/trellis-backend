package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.UserDisplayNames;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.video.mapper.TranslationProviderMapper;
import io.trellis.learningcontent.application.video.port.TranslationProviderChangeRecord;
import io.trellis.learningcontent.application.video.port.TranslationProviderQueries;
import io.trellis.learningcontent.application.video.support.PolicyChangesRequest;
import io.trellis.learningcontent.application.video.view.TranslationProviderChangeSetView;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Who changed what, newest first, with names rather than ids. */
@Service
@RequiredArgsConstructor
public class ListTranslationProviderChangesUseCase {
  private final TranslationProviderQueries queries;
  private final UserDisplayNames names;

  @SecurityAudited(value = SecurityAction.TRANSLATION_PROVIDER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = TranslationProviderPermissions.MANAGE)
  @Transactional(readOnly = true)
  @Observed(name = "video.translation.provider.changes")
  public CursorPage<TranslationProviderChangeSetView> execute(
      final RequestContext ctx, final PolicyChangesRequest request) {
    final CursorPage<TranslationProviderChangeRecord> page =
        queries.changes(request.after(), request.first());
    final Map<Long, String> authors =
        names.namesOf(
            page.items().stream()
                .map(TranslationProviderChangeRecord::changedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

    // A null author is the system, and an empty map refuses a null key.
    return page.map(
        record ->
            TranslationProviderMapper.toTranslationProviderChangeSetView(
                record, record.changedBy() == null ? null : authors.get(record.changedBy())));
  }
}
