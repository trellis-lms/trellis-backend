package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.application.video.view.CaptionChangeView;
import java.time.Instant;
import java.util.List;

/** One save as stored: the author is still an id. */
public record CaptionChangeRecord(
    Long changeSetId, Instant changedAt, Long changedBy, List<CaptionChangeView> changes) {}
