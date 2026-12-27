package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.CaptionTrackKind;
import io.trellis.learningcontent.api.dto.CefrLevel;
import io.trellis.learningcontent.api.dto.LengthBand;
import io.trellis.learningcontent.api.dto.VideoKind;
import io.trellis.learningcontent.application.video.view.FacetCountView;
import io.trellis.learningcontent.application.video.view.HiddenVideoView;
import io.trellis.learningcontent.application.video.view.PublicVideoFacetsView;
import io.trellis.learningcontent.application.video.view.PublicVideoView;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Turns the column arrays of the public list statements into views, column by column. */
final class PublicVideoRows {
  private PublicVideoRows() {}

  static PublicVideoView toPublicVideoView(final Object[] row) {
    final Integer duration = row[3] == null ? null : ((Number) row[3]).intValue();
    return new PublicVideoView(
        (String) row[0],
        (String) row[1],
        (String) row[2],
        duration,
        (String) row[4],
        (String) row[12],
        (String) row[5],
        CaptionTrackKind.valueOf((String) row[6]),
        (Boolean) row[13],
        row[7] == null ? null : VideoKind.valueOf((String) row[7]),
        row[8] == null ? null : WordTopic.valueOf((String) row[8]),
        row[9] == null ? null : CefrLevel.valueOf((String) row[9]),
        duration == null ? null : LengthBand.of(duration),
        ((Number) row[10]).intValue(),
        String.valueOf(((Number) row[11]).longValue()));
  }

  static HiddenVideoView toHiddenVideoView(final Object[] row) {
    return new HiddenVideoView(
        (String) row[0],
        (String) row[1],
        (String) row[2],
        (String) row[3],
        (Instant) row[4],
        ((Number) row[5]).intValue());
  }

  /** Rows of (filter, value, count); a null value counts the videos that have none. */
  static PublicVideoFacetsView toFacets(final List<?> rows) {
    final Map<String, List<FacetCountView>> facets = new HashMap<>();
    for (final Object each : rows) {
      final Object[] row = (Object[]) each;
      if (row[1] != null) {
        facets
            .computeIfAbsent((String) row[0], ignored -> new ArrayList<>())
            .add(new FacetCountView((String) row[1], ((Number) row[2]).longValue()));
      }
    }
    return new PublicVideoFacetsView(
        facets.getOrDefault("language", List.of()),
        facets.getOrDefault("kind", List.of()),
        facets.getOrDefault("topic", List.of()),
        facets.getOrDefault("level", List.of()),
        facets.getOrDefault("length", List.of()),
        facets.getOrDefault("captionKind", List.of()));
  }
}
