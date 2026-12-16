package io.trellis.assessment.web.rest.dto.authoring;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Every item id of the set, once each, in the order they should have. */
public record ReorderItemsRequest(@NotNull List<@NotNull String> itemIds) {}
