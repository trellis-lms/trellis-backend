package io.trellis.classroom.web.rest.dto;

import io.trellis.classroom.application.classpost.view.MyClassPostView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record MyClassPostPage(
    @NotNull List<MyClassPostView> items, String nextCursor, boolean hasNext) {}
