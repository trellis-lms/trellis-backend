package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The values each filter can take over the videos the search matches, whatever filters are chosen.
 * Videos without a value are not counted under that filter.
 */
public record PublicVideoFacetsView(
    @NotNull List<FacetCountView> language,
    @NotNull List<FacetCountView> kind,
    @NotNull List<FacetCountView> topic,
    @NotNull List<FacetCountView> level,
    @NotNull List<FacetCountView> length,
    @NotNull List<FacetCountView> captionKind) {}
