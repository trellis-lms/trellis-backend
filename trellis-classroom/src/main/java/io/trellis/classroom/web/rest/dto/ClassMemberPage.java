package io.trellis.classroom.web.rest.dto;

import io.trellis.classroom.application.teachingclass.view.ClassMemberView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ClassMemberPage(
    @NotNull List<ClassMemberView> items, String nextCursor, boolean hasNext) {}
