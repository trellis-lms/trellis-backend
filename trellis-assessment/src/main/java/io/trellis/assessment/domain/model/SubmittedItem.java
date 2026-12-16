package io.trellis.assessment.domain.model;

import io.trellis.assessment.api.dto.ItemType;
import java.util.List;

/**
 * An item as the client sent it, before any rule has run: every member of every type is present and
 * nullable, and nothing is copied. {@code SubmittedItemRules} reports everything wrong at once;
 * only what passes becomes {@link ItemDefinition}.
 */
public record SubmittedItem(
    ItemType type,
    String prompt,
    String explanation,
    MediaAnchor mediaAnchor,
    List<ChoiceOption> options,
    List<String> correctOptionIds,
    Boolean statementIsTrue,
    List<String> acceptedAnswers,
    String clozeText,
    List<ClozeBlank> blanks,
    List<PairEntry> leftEntries,
    List<PairEntry> rightEntries,
    List<PairMatch> matches) {}
