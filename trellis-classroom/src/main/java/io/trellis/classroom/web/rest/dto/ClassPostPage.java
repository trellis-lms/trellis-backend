package io.trellis.classroom.web.rest.dto;

import io.trellis.classroom.application.classpost.view.ClassPostView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ClassPostPage(
    @NotNull List<ClassPostView> items, String nextCursor, boolean hasNext) {}
