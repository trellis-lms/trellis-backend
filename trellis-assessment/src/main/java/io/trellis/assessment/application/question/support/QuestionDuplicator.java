package io.trellis.assessment.application.question.support;

import io.trellis.assessment.domain.question.model.AnswerKey;
import io.trellis.assessment.domain.question.model.ContentEntry;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.QuestionContent;
import io.trellis.platform.media.api.MediaCopies;
import io.trellis.platform.media.api.MediaTokens;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Makes another person's question the caller's own: a new question with the same text, answer key,
 * explanation and pictures, which its new owner may edit and which outlives any share.
 */
@Service
@RequiredArgsConstructor
public class QuestionDuplicator {

  private final QuestionWriter questionWriter;
  private final MediaCopies mediaCopies;

  public QuestionWriter.Written duplicate(
      final Long ownerId, final Long bankId, final QuestionBody source) {
    return questionWriter.create(ownerId, bankId, withOwnPictures(ownerId, source));
  }

  private QuestionBody withOwnPictures(final Long ownerId, final QuestionBody body) {
    final Set<String> refs = new LinkedHashSet<>();
    QuestionPictures.refsOf(body).values().forEach(refs::addAll);
    if (refs.isEmpty()) {
      return body;
    }
    final Map<String, String> own = mediaCopies.copy(ownerId, refs);
    final QuestionContent content = body.content();
    final AnswerKey key = body.answerKey();
    return new QuestionBody(
        body.type(),
        MediaTokens.withRefs(body.prompt(), own),
        new QuestionContent(
            entries(content.options(), own),
            entries(content.statements(), own),
            entries(content.leftEntries(), own),
            entries(content.rightEntries(), own),
            entries(content.items(), own)),
        new AnswerKey(
            key.correctOptionIds(),
            key.correct(),
            key.statementAnswers(),
            key.acceptedAnswers().stream()
                .map(answer -> MediaTokens.withRefs(answer, own))
                .toList(),
            key.pairs(),
            key.order()),
        MediaTokens.withRefs(body.explanation(), own),
        body.subject(),
        body.topic(),
        body.difficulty(),
        body.language());
  }

  private static List<ContentEntry> entries(
      final List<ContentEntry> entries, final Map<String, String> own) {
    return entries.stream()
        .map(entry -> new ContentEntry(entry.id(), MediaTokens.withRefs(entry.text(), own)))
        .toList();
  }
}
