package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.CaptionSourcePermissions;
import io.trellis.learningcontent.application.video.mapper.CaptionSourceMapper;
import io.trellis.learningcontent.application.video.port.CaptionUsageRepository;
import io.trellis.learningcontent.application.video.view.CaptionProviderUsageView;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Calls and cost per paying account and UTC day, days without a call included. */
@Service
@RequiredArgsConstructor
public class GetCaptionUsageUseCase {
  private static final Set<Integer> PERIODS = Set.of(7, 30);

  private final CaptionUsageRepository usage;

  @SecurityAudited(value = SecurityAction.CAPTION_SOURCE_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = CaptionSourcePermissions.MANAGE)
  @Transactional(readOnly = true)
  @Observed(name = "video.caption.source.usage")
  public List<CaptionProviderUsageView> execute(final RequestContext ctx, final int days) {
    if (!PERIODS.contains(days)) {
      throw VideoErrors.unsupportedUsagePeriod();
    }

    final LocalDate today = LocalDate.ofInstant(ctx.requestTime(), ZoneOffset.UTC);
    final LocalDate from = today.minusDays(days - 1L);
    return CaptionSourceMapper.toCaptionProviderUsageViews(
        usage.perAccount(from, today), from, today);
  }
}
