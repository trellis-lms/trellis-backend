package io.trellis.classroom.web.rest.dto;

import io.trellis.classroom.application.teachingclass.view.ClassListItemView;
import io.trellis.classroom.application.teachingclass.view.ClassTotalsView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ClassPage(
    @NotNull List<ClassListItemView> items,
    String nextCursor,
    boolean hasNext,
    @NotNull ClassTotalsView totals) {}
