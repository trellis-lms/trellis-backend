package io.trellis.assessment.application.livechallenge.support;

import io.trellis.assessment.AssessmentModule;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeQueries;
import io.trellis.assessment.application.question.support.QuestionPictures;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.media.api.MediaAccessPolicy;
import io.trellis.platform.media.api.MediaField;
import io.trellis.platform.media.api.MediaReference;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Opens question pictures to the players of a room, each place from the moment the room shows it.
 * Accepted answers' pictures stay closed.
 */
@Service
@RequiredArgsConstructor
public class LivePictureAccess implements MediaAccessPolicy {
  private final LiveChallengeQueries queries;

  @Override
  public boolean canRead(final RequestContext ctx, final List<MediaReference> references) {
    final List<Long> prompts = shownIn(references, MediaField.PROMPT);
    final List<Long> choices = shownIn(references, MediaField.CHOICE);
    final List<Long> explanations = shownIn(references, MediaField.EXPLANATION);
    if (prompts.isEmpty() && choices.isEmpty() && explanations.isEmpty()) {
      return false;
    }
    return ActorIds.userIdOf(ctx.actor())
        .filter(userId -> queries.playerMaySee(userId, prompts, choices, explanations))
        .isPresent();
  }

  private static List<Long> shownIn(final List<MediaReference> references, final MediaField field) {
    return references.stream()
        .filter(reference -> reference.field() == field)
        .map(MediaReference::owner)
        .filter(
            owner ->
                AssessmentModule.NAME.equals(owner.module())
                    && QuestionPictures.OWNER_TYPE.equals(owner.type()))
        .map(owner -> owner.id())
        .toList();
  }
}
