package io.trellis.classroom.web.rest.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Names only: a student learns nothing else about a classmate. */
public record MyClassmatePage(@NotNull List<String> items, String nextCursor, boolean hasNext) {}
