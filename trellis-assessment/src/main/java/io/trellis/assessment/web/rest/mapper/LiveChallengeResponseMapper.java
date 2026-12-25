package io.trellis.assessment.web.rest.mapper;

import io.trellis.assessment.api.live.LiveSettings;
import io.trellis.assessment.application.livechallenge.view.LiveChallengeHeadView;
import io.trellis.assessment.application.livechallenge.view.MyLiveChallengeItemView;
import io.trellis.assessment.domain.livechallenge.model.LiveRules;
import io.trellis.assessment.web.rest.dto.live.LiveChallengePage;
import io.trellis.assessment.web.rest.dto.live.MyLiveChallengePage;
import io.trellis.common.page.CursorPage;

public final class LiveChallengeResponseMapper {
  private LiveChallengeResponseMapper() {}

  public static LiveChallengePage toLiveChallengePage(
      final CursorPage<LiveChallengeHeadView> page) {
    return new LiveChallengePage(page.items(), page.nextCursor(), page.hasNext());
  }

  public static MyLiveChallengePage toMyLiveChallengePage(
      final CursorPage<MyLiveChallengeItemView> page) {
    return new MyLiveChallengePage(page.items(), page.nextCursor(), page.hasNext());
  }

  public static LiveRules toRules(final LiveSettings settings) {
    if (settings == null) {
      return new LiveRules(LiveRules.DEFAULT_SECONDS, true, true);
    }
    return new LiveRules(
        settings.secondsPerQuestion() == null
            ? LiveRules.DEFAULT_SECONDS
            : settings.secondsPerQuestion(),
        !Boolean.FALSE.equals(settings.speedPoints()),
        !Boolean.FALSE.equals(settings.showLeaderboard()));
  }
}
