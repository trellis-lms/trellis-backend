package io.trellis.classroom.web.rest.dto;

import io.trellis.classroom.application.teachingclass.view.ClassInviteView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ClassInvitePage(
    @NotNull List<ClassInviteView> items, String nextCursor, boolean hasNext) {}
