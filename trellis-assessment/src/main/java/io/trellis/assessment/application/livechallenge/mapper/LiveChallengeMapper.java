package io.trellis.assessment.application.livechallenge.mapper;

import io.trellis.assessment.api.dto.LiveChallengeState;
import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.api.live.LiveOption;
import io.trellis.assessment.api.live.LiveSettings;
import io.trellis.assessment.application.livechallenge.view.LiveChallengeHeadView;
import io.trellis.assessment.application.livechallenge.view.MyLiveChallengeItemView;
import io.trellis.assessment.application.livechallenge.view.MyLiveStandingView;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.assessment.domain.livechallenge.model.LiveRules;
import io.trellis.assessment.domain.livechallenge.policy.LiveQuestions;
import io.trellis.assessment.domain.question.model.QuestionBody;
import java.util.List;

public final class LiveChallengeMapper {
  private LiveChallengeMapper() {}

  public static LiveChallengeHeadView toHeadView(
      final LiveChallenge room,
      final String examTitle,
      final String className,
      final String teacherName,
      final int playerCount) {
    return new LiveChallengeHeadView(
        room.id().toString(),
        room.classId().toString(),
        className,
        teacherName,
        room.questionSetId().toString(),
        examTitle,
        toSettings(room.rules()),
        toState(room),
        room.phase(),
        room.position(),
        room.questionCount(),
        room.skippedCount(),
        playerCount,
        room.createdAt(),
        room.startedAt(),
        room.finishedAt());
  }

  public static MyLiveChallengeItemView toMyItemView(
      final LiveChallengeHeadView challenge, final MyLiveStandingView mine) {
    return new MyLiveChallengeItemView(challenge, mine);
  }

  public static LiveSettings toSettings(final LiveRules rules) {
    return new LiveSettings(
        rules.secondsPerQuestion(), rules.speedPoints(), rules.showLeaderboard());
  }

  public static LiveChallengeState toState(final LiveChallenge room) {
    return switch (room.phase()) {
      case FINISHED -> LiveChallengeState.FINISHED;
      case CANCELLED -> LiveChallengeState.CANCELLED;
      case LOBBY, PREPARE, OPEN, CLOSING, REVEAL -> LiveChallengeState.OPEN;
    };
  }

  /** The choices with their texts; a true/false question's carry no text of their own. */
  public static List<LiveOption> toOptions(final QuestionBody body) {
    if (body.type() == QuestionType.TRUE_FALSE) {
      return LiveQuestions.choiceIds(body).stream().map(id -> new LiveOption(id, null)).toList();
    }
    return body.content().options().stream()
        .map(option -> new LiveOption(option.id(), option.text()))
        .toList();
  }
}
