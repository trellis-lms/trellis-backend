package io.trellis.assessment.application.gradebook.support;

import io.trellis.assessment.application.gradebook.mapper.GradebookMapper;
import io.trellis.assessment.application.gradebook.port.GradebookRow;
import io.trellis.assessment.application.gradebook.port.GradebookScope;
import io.trellis.assessment.application.gradebook.view.GradebookRowView;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.identity.api.UserContact;
import java.util.List;
import java.util.Map;

/**
 * The people in a teacher's seats, with what is shown about them, and the scope the statement
 * reads.
 */
public record GradebookStudents(
    GradebookScope scope, Map<Taker, UserContact> contacts, Map<Long, String> classNames) {
  private static final UserContact UNKNOWN = new UserContact("", null);

  public List<GradebookRowView> viewsOf(final List<GradebookRow> rows) {
    return rows.stream()
        .map(
            row ->
                GradebookMapper.toRowView(
                    row,
                    contacts.getOrDefault(row.taker(), UNKNOWN),
                    row.classId() == null ? null : classNames.get(row.classId())))
        .toList();
  }
}
