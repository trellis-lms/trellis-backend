package io.trellis.learningcontent.application.wordmeaning.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.wordmeaning.port.WordQuestion;
import io.trellis.learningcontent.application.wordmeaning.support.WordMeaningLookup;
import io.trellis.learningcontent.application.wordmeaning.view.WordMeaningView;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.wordmeaning.model.WordMeaning;
import io.trellis.learningcontent.domain.wordmeaning.policy.Pronunciations;
import io.trellis.learningcontent.domain.wordmeaning.policy.WordKeys;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * What a tapped word means in its line. One answer per word, line and pair of languages is shared
 * by every learner. Deliberately not transactional: a provider may be talked to.
 */
@Service
@RequiredArgsConstructor
public class LookUpWordMeaningUseCase {
  private final WordMeaningLookup lookup;
  private final ValidationPipeline<LookUpWordMeaningCommand> validationPipeline;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Observed(name = "video.word.meaning")
  public WordMeaningView execute(final RequestContext ctx, final LookUpWordMeaningCommand command) {
    validationPipeline.validate(ctx, command);

    final String source = LanguageCode.ofCaptions(command.sourceLanguage()).orElseThrow().value();
    final String word = command.word().strip();
    final WordMeaning meaning =
        lookup.of(
            WordKeys.keyOf(word, command.line(), source, command.targetLanguage()),
            new WordQuestion(
                word, command.line().strip(), source, command.targetLanguage(), List.of()),
            transcriptIdOf(command.transcriptId()));

    return new WordMeaningView(
        meaning.meaning(),
        meaning.wordClass(),
        meaning.explanation(),
        meaning.pronunciation(),
        meaning.reading(),
        Pronunciations.ofCard(source, word, meaning.pronunciation(), meaning.reading()));
  }

  // Who may read a transcript's readings here is who may read them at their own endpoint: a
  // transcript has no owner, so the feature flag and permission above are the whole rule. Readings
  // are an extra: an id that names no transcript only means there are none.
  private static Long transcriptIdOf(final String id) {
    try {
      return id == null ? null : EntityIds.parse(id);
    } catch (final IllegalArgumentException malformed) {
      return null;
    }
  }
}
