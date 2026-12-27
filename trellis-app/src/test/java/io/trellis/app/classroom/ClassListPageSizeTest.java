package io.trellis.app.classroom;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.classroom.application.teachingclass.usecase.reading.ListInvitesQuery;
import io.trellis.classroom.application.teachingclass.usecase.reading.ListMembersQuery;
import io.trellis.common.page.PageSize;
import org.junit.jupiter.api.Test;

class ClassListPageSizeTest {
  private static final int OVERSIZED = 10_000;

  @Test
  void rosterAndInvitePagesAreClampedToTheGlobalMaximum() {
    // When & Then
    assertEquals(PageSize.MAX, new ListMembersQuery(false, OVERSIZED, null).first());
    assertEquals(PageSize.MAX, new ListInvitesQuery(OVERSIZED, null).first());
  }
}
