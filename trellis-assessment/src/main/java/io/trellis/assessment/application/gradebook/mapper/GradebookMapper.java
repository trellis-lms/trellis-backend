package io.trellis.assessment.application.gradebook.mapper;

import io.trellis.assessment.application.gradebook.port.GradebookRow;
import io.trellis.assessment.application.gradebook.view.GradebookRowView;
import io.trellis.identity.api.UserContact;

public final class GradebookMapper {
  private GradebookMapper() {}

  public static GradebookRowView toRowView(
      final GradebookRow row, final UserContact contact, final String className) {
    return new GradebookRowView(
        row.taker().studentIdText(),
        row.taker().guestIdText(),
        contact.name(),
        contact.email(),
        row.entry(),
        row.classId() == null ? null : row.classId().toString(),
        className,
        row.roundId().toString(),
        row.roundName(),
        row.givenAt(),
        row.dueAt(),
        row.handInStatus(),
        row.handedInAt(),
        row.markingStatus(),
        row.score(),
        row.maxScore(),
        row.scoreOutOfTen(),
        row.attemptId() == null ? null : row.attemptId().toString());
  }
}
