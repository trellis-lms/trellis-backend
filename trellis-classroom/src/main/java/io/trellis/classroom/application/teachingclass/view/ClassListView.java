package io.trellis.classroom.application.teachingclass.view;

import io.trellis.common.page.CursorPage;

/** One page of a teacher's classes, with figures over all their active classes. */
public record ClassListView(CursorPage<ClassListItemView> page, ClassTotalsView totals) {}
