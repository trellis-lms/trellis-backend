package io.trellis.assessment.application.question.support;

import io.trellis.assessment.AssessmentModule;
import io.trellis.assessment.domain.question.model.ContentEntry;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.QuestionContent;
import io.trellis.assessment.domain.question.model.QuestionRevision;
import io.trellis.platform.media.api.MediaField;
import io.trellis.platform.media.api.MediaOwner;
import io.trellis.platform.media.api.MediaReferences;
import io.trellis.platform.media.api.MediaTokens;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The pictures a question revision shows, per field. A revision is immutable and every exam
 * revision pins the question revisions it holds, so the references belong to the question revision:
 * a picture stays while any saved exam, old revisions included, can still show it.
 */
@Service
@RequiredArgsConstructor
public class QuestionPictures {
  /** {@code media_ref.owner_type} of a question revision. */
  public static final String OWNER_TYPE = "QUESTION_REVISION";

  /** The fields a paper shows while it is sat: never an explanation or an answer. */
  public static final Set<MediaField> ON_THE_PAPER = Set.of(MediaField.PROMPT, MediaField.CHOICE);

  private final MediaReferences mediaReferences;

  /** Records the pictures of a revision just written; each must be a ready picture of the owner. */
  public void record(final Long ownerId, final QuestionRevision revision) {
    final Map<MediaField, Set<String>> refs = refsOf(revision.body());
    if (refs.isEmpty()) {
      return;
    }
    mediaReferences.replace(
        ownerId, new MediaOwner(AssessmentModule.NAME, OWNER_TYPE, revision.id()), refs);
  }

  public static Map<MediaField, Set<String>> refsOf(final QuestionBody body) {
    final QuestionContent content = body.content();
    final List<String> choices =
        Stream.of(
                content.options(),
                content.statements(),
                content.leftEntries(),
                content.rightEntries(),
                content.items())
            .flatMap(List::stream)
            .map(ContentEntry::text)
            .toList();
    final Map<MediaField, Set<String>> refs = new EnumMap<>(MediaField.class);
    put(refs, MediaField.PROMPT, MediaTokens.refsIn(body.prompt()));
    put(refs, MediaField.CHOICE, MediaTokens.refsIn(choices));
    put(refs, MediaField.EXPLANATION, MediaTokens.refsIn(body.explanation()));
    put(refs, MediaField.ANSWER, MediaTokens.refsIn(body.answerKey().acceptedAnswers()));
    return refs;
  }

  private static void put(
      final Map<MediaField, Set<String>> refs, final MediaField field, final Set<String> found) {
    if (!found.isEmpty()) {
      refs.put(field, found);
    }
  }
}
