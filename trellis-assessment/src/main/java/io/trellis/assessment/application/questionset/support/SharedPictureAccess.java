package io.trellis.assessment.application.questionset.support;

import io.trellis.assessment.AssessmentModule;
import io.trellis.assessment.application.question.support.QuestionPictures;
import io.trellis.assessment.application.questionset.port.QuestionSetShares;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.media.api.MediaAccessPolicy;
import io.trellis.platform.media.api.MediaReference;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Opens the pictures of a shared exam to the people it is shared with: those in a prompt or a
 * choice, never those in an explanation or an answer.
 */
@Service
@RequiredArgsConstructor
public class SharedPictureAccess implements MediaAccessPolicy {
  private final QuestionSetShares shares;
  private final ShareReading shareReading;

  @Override
  public boolean canRead(final RequestContext ctx, final List<MediaReference> references) {
    final List<Long> shown =
        references.stream()
            .filter(reference -> QuestionPictures.ON_THE_PAPER.contains(reference.field()))
            .map(MediaReference::owner)
            .filter(
                owner ->
                    AssessmentModule.NAME.equals(owner.module())
                        && QuestionPictures.OWNER_TYPE.equals(owner.type()))
            .map(owner -> owner.id())
            .toList();
    return !shown.isEmpty()
        && ActorIds.userIdOf(ctx.actor())
            .filter(userId -> shares.sharesQuestion(userId, shown))
            .isPresent()
        && shareReading.allowed(ctx);
  }
}
