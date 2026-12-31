package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.PublicVideoQueries;
import io.trellis.learningcontent.application.video.view.PublicVideoSectionsView;
import io.trellis.learningcontent.domain.video.value.PublicVideoSort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The public list grouped by topic in one read, so a page of topics does not ask once per topic.
 */
@Service
@RequiredArgsConstructor
public class ListPublicVideoSectionsUseCase {
  private static final int DEFAULT_PER_TOPIC = 4;
  private static final int MAX_PER_TOPIC = 12;

  private final PublicVideoQueries queries;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = {VideoPermissions.STUDY, PublicVideoPermissions.MODERATE})
  @Transactional(readOnly = true)
  @Observed(name = "video.public.sections")
  public PublicVideoSectionsView execute(
      final RequestContext ctx, final PublicVideoSort sort, final Integer perTopic) {
    final int size =
        perTopic == null || perTopic <= 0 ? DEFAULT_PER_TOPIC : Math.min(perTopic, MAX_PER_TOPIC);
    return queries.sections(sort, size);
  }
}
