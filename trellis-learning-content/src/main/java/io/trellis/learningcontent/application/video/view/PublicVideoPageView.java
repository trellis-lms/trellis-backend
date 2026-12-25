package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * One numbered page of the public list.
 *
 * @param page starts at 0
 * @param total videos matching the search and filters, over all pages
 */
public record PublicVideoPageView(
    @NotNull List<PublicVideoView> items,
    @NotNull int page,
    @NotNull int size,
    @NotNull long total,
    @NotNull PublicVideoFacetsView facets) {}
