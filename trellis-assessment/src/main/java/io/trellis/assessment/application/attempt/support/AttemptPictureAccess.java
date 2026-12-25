package io.trellis.assessment.application.attempt.support;

import io.trellis.assessment.AssessmentModule;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.question.support.QuestionPictures;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.media.api.MediaAccessPolicy;
import io.trellis.platform.media.api.MediaField;
import io.trellis.platform.media.api.MediaReference;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Opens the pictures of a paper to the students who sit it: those in a prompt or a choice, never
 * those in an explanation or an answer.
 */
@Service
@RequiredArgsConstructor
public class AttemptPictureAccess implements MediaAccessPolicy {
  private static final Set<MediaField> ON_THE_PAPER = Set.of(MediaField.PROMPT, MediaField.CHOICE);

  private final AttemptRepository attemptRepository;

  @Override
  public boolean canRead(final RequestContext ctx, final List<MediaReference> references) {
    final List<Long> shown =
        references.stream()
            .filter(reference -> ON_THE_PAPER.contains(reference.field()))
            .map(MediaReference::owner)
            .filter(
                owner ->
                    AssessmentModule.NAME.equals(owner.module())
                        && QuestionPictures.OWNER_TYPE.equals(owner.type()))
            .map(owner -> owner.id())
            .toList();
    return !shown.isEmpty()
        && ActorIds.userIdOf(ctx.actor())
            .filter(userId -> attemptRepository.hasPaperWith(Taker.student(userId), shown))
            .isPresent();
  }
}
