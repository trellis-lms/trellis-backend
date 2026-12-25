package io.trellis.assessment.application.livechallenge.runtime;

import io.trellis.assessment.application.livechallenge.support.LiveChallengeProperties;
import io.trellis.assessment.application.livechallenge.support.LiveMetrics;
import io.trellis.assessment.application.livechallenge.usecase.room.BeginLiveClosingUseCase;
import io.trellis.assessment.application.livechallenge.usecase.room.CloseLiveQuestionUseCase;
import io.trellis.assessment.application.livechallenge.usecase.room.FinishLiveChallengeUseCase;
import io.trellis.assessment.application.livechallenge.usecase.room.LoadLiveRoomUseCase;
import io.trellis.assessment.application.livechallenge.usecase.room.MarkLiveTeacherSeenUseCase;
import io.trellis.assessment.application.livechallenge.usecase.room.NameLivePlayersUseCase;
import io.trellis.assessment.application.livechallenge.usecase.room.OpenLiveQuestionUseCase;
import io.trellis.assessment.application.livechallenge.usecase.room.PauseLiveChallengeUseCase;
import io.trellis.assessment.application.livechallenge.usecase.room.PrepareLiveQuestionUseCase;
import io.trellis.assessment.application.livechallenge.usecase.room.RemoveLivePlayerUseCase;
import io.trellis.assessment.application.livechallenge.usecase.room.SeatLivePlayersUseCase;
import io.trellis.assessment.application.livechallenge.usecase.room.StoreLiveAnswersUseCase;
import io.trellis.platform.media.api.MediaLinks;
import java.time.Clock;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.stereotype.Component;

/** What every room of this process works with. */
@Component
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
class RoomDependencies {
  private final LoadLiveRoomUseCase load;
  private final SeatLivePlayersUseCase seat;
  private final NameLivePlayersUseCase nameThem;
  private final PrepareLiveQuestionUseCase prepare;
  private final OpenLiveQuestionUseCase open;
  private final BeginLiveClosingUseCase beginClosing;
  private final CloseLiveQuestionUseCase close;
  private final StoreLiveAnswersUseCase store;
  private final RemoveLivePlayerUseCase remove;
  private final FinishLiveChallengeUseCase finish;
  private final MarkLiveTeacherSeenUseCase teacherSeen;
  private final PauseLiveChallengeUseCase pause;
  private final LiveChallengeProperties properties;
  private final LiveMetrics metrics;
  private final LiveCodec codec;
  private final MediaLinks mediaLinks;
  private final Clock clock;
}
