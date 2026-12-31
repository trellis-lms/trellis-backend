package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The public list by topic, the fullest topic first.
 *
 * @param total every listed video, including those with no topic yet, which are in no section
 */
public record PublicVideoSectionsView(
    @NotNull long total,
    @NotNull List<PublicVideoSectionView> sections,
    @NotNull PublicVideoFacetsView facets) {}
