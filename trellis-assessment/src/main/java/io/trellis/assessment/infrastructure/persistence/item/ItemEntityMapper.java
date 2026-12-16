package io.trellis.assessment.infrastructure.persistence.item;

import io.trellis.assessment.api.dto.ItemType;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.domain.model.AnswerKey;
import io.trellis.assessment.domain.model.Item;
import io.trellis.assessment.domain.model.ItemContent;
import io.trellis.assessment.domain.model.ItemDefinition;
import io.trellis.assessment.domain.model.MediaAnchor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * The one place that converts between an item and its row, and the only one that knows the shape of
 * the two JSONB documents. The item type column says which record a document is, so the documents
 * carry no type tag: a stored value can never name a class.
 */
@Component
@RequiredArgsConstructor
class ItemEntityMapper {
  /** Types whose content is the prompt alone have nothing to store. */
  private static final String EMPTY_DOCUMENT = "{}";

  private final JsonMapper json;

  Item toDomain(final ItemEntity entity) {
    final ItemType type = entity.getType();
    final MediaAnchor mediaAnchor =
        entity.getMediaAnchorVideoId() == null
            ? null
            : new MediaAnchor(
                entity.getMediaAnchorVideoId(),
                entity.getMediaAnchorStartMs(),
                entity.getMediaAnchorEndMs());

    return new Item(
        entity.getId(),
        entity.getItemSetId(),
        entity.getPosition(),
        new ItemDefinition(
            type,
            entity.getPrompt(),
            readContent(type, entity.getContent()),
            readKey(type, entity.getAnswerKey()),
            entity.getExplanation(),
            mediaAnchor),
        entity.getVersion(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  ItemEntity toNewRow(final Item.Draft draft) {
    final ItemEntity entity = new ItemEntity();
    entity.setItemSetId(draft.itemSetId());
    entity.setPosition(draft.position());
    entity.setVersion(draft.version());
    entity.setCreatedAt(draft.createdAt());
    entity.setUpdatedAt(draft.updatedAt());
    copyDefinitionTo(entity, draft.details());
    return entity;
  }

  /** Copies the editable part, for a new row and for the parameters of an update alike. */
  void copyDefinitionTo(final ItemEntity entity, final ItemDefinition details) {
    entity.setType(details.type());
    entity.setPrompt(details.prompt());
    entity.setContent(write(details.content()));
    entity.setAnswerKey(write(details.answerKey()));
    entity.setExplanation(details.explanation());
    final MediaAnchor mediaAnchor = details.mediaAnchor();
    entity.setMediaAnchorVideoId(mediaAnchor == null ? null : mediaAnchor.videoId());
    entity.setMediaAnchorStartMs(mediaAnchor == null ? null : mediaAnchor.startMs());
    entity.setMediaAnchorEndMs(mediaAnchor == null ? null : mediaAnchor.endMs());
  }

  private String write(final Object document) {
    if (document instanceof ItemContent.TrueFalse || document instanceof ItemContent.ShortAnswer) {
      return EMPTY_DOCUMENT;
    }
    try {
      return json.writeValueAsString(document);
    } catch (JacksonException failure) {
      throw new IllegalStateException(AssessmentMessages.ITEM_CONTENT_UNWRITABLE, failure);
    }
  }

  private ItemContent readContent(final ItemType type, final String document) {
    return switch (type) {
      case SINGLE_CHOICE, MULTIPLE_CHOICE -> read(document, ItemContent.Choice.class);
      case TRUE_FALSE -> new ItemContent.TrueFalse();
      case SHORT_ANSWER -> new ItemContent.ShortAnswer();
      case CLOZE -> read(document, ItemContent.Cloze.class);
      case PAIR -> read(document, ItemContent.Pair.class);
    };
  }

  private AnswerKey readKey(final ItemType type, final String document) {
    return switch (type) {
      case SINGLE_CHOICE, MULTIPLE_CHOICE -> read(document, AnswerKey.Choice.class);
      case TRUE_FALSE -> read(document, AnswerKey.TrueFalse.class);
      case SHORT_ANSWER -> read(document, AnswerKey.ShortAnswer.class);
      case CLOZE -> read(document, AnswerKey.Cloze.class);
      case PAIR -> read(document, AnswerKey.Pair.class);
    };
  }

  private <T> T read(final String document, final Class<T> type) {
    try {
      return json.readValue(document, type);
    } catch (JacksonException failure) {
      throw new IllegalStateException(AssessmentMessages.ITEM_CONTENT_UNREADABLE, failure);
    }
  }
}
