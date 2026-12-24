package io.trellis.assessment.web.rest.mapper;

import io.trellis.assessment.application.round.view.RoundListItemView;
import io.trellis.assessment.web.rest.dto.rounds.RoundPage;
import io.trellis.common.page.CursorPage;

public final class RoundResponseMapper {
  private RoundResponseMapper() {}

  public static RoundPage toRoundPage(final CursorPage<RoundListItemView> page) {
    return new RoundPage(page.items(), page.nextCursor(), page.hasNext());
  }
}
