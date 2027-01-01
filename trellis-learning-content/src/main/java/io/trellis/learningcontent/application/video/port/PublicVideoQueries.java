package io.trellis.learningcontent.application.video.port;

import io.trellis.common.page.OffsetPage;
import io.trellis.learningcontent.application.video.view.HiddenVideoView;
import io.trellis.learningcontent.application.video.view.PublicVideoFacetsView;
import io.trellis.learningcontent.application.video.view.PublicVideoSectionsView;
import io.trellis.learningcontent.application.video.view.PublicVideoView;
import io.trellis.learningcontent.domain.video.value.PublicVideoFilter;
import io.trellis.learningcontent.domain.video.value.PublicVideoSort;

/** Reads of the public list: videos that are listable, and those an admin hid. */
public interface PublicVideoQueries {
  OffsetPage<PublicVideoView> page(
      PublicVideoFilter filter, PublicVideoSort sort, int page, int size);

  /** Every listed video by topic, each topic cut to its first {@code perTopic}. */
  PublicVideoSectionsView sections(PublicVideoSort sort, int perTopic);

  PublicVideoFacetsView facets(String search);

  /** Listed videos whose sorting nobody has confirmed, the latest attempt first. */
  OffsetPage<PublicVideoView> pageToReview(int page, int size);

  OffsetPage<HiddenVideoView> pageHidden(int page, int size);
}
