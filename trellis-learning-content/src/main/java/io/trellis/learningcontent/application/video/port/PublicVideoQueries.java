package io.trellis.learningcontent.application.video.port;

import io.trellis.common.page.OffsetPage;
import io.trellis.learningcontent.application.video.view.HiddenVideoView;
import io.trellis.learningcontent.application.video.view.PublicVideoFacetsView;
import io.trellis.learningcontent.application.video.view.PublicVideoView;
import io.trellis.learningcontent.domain.video.value.PublicVideoFilter;

/** Reads of the public list: videos that are listable, and those an admin hid. */
public interface PublicVideoQueries {
  OffsetPage<PublicVideoView> page(PublicVideoFilter filter, int page, int size);

  PublicVideoFacetsView facets(String search);

  OffsetPage<HiddenVideoView> pageHidden(int page, int size);
}
