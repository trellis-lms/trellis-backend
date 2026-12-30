package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.common.page.Cursor;
import io.trellis.common.page.CursorCodec;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.video.port.TranslationProviderChangeRecord;
import io.trellis.learningcontent.application.video.port.TranslationProviderQueries;
import io.trellis.platform.persistence.keyset.FilteredSelect;
import io.trellis.platform.persistence.keyset.KeyType;
import io.trellis.platform.persistence.keyset.KeysetQuery;
import io.trellis.platform.persistence.keyset.KeysetQuery.SortKey;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** One statement picks the saves of the page, a second reads all their changes. */
@Repository
@RequiredArgsConstructor
class JpaTranslationProviderQueries implements TranslationProviderQueries {
  // Every save has exactly one row with ordinal 0, so paging over those pages over saves.
  private static final String SELECT_SAVES =
      "SELECT c.* FROM translation_provider_change c WHERE c.ordinal = 0";
  private static final KeysetQuery NEWEST_FIRST =
      KeysetQuery.descending(SortKey.of("c.change_set_id", KeyType.LONG));

  @PersistenceContext private EntityManager entityManager;

  private final TranslationProviderChangeJpaRepository changes;
  private final CursorCodec cursors;

  @Override
  public CursorPage<TranslationProviderChangeRecord> changes(final String after, final int limit) {
    final Cursor cursor = after == null ? null : cursors.decode(after);
    final FilteredSelect select =
        FilteredSelect.from(SELECT_SAVES).seek(NEWEST_FIRST, cursor, limit);

    final Query query =
        entityManager.createNativeQuery(select.sql(), TranslationProviderChangeEntity.class);
    select.parameters().forEach(query::setParameter);
    final List<TranslationProviderChangeEntity> heads = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      heads.add((TranslationProviderChangeEntity) row);
    }

    final CursorPage<TranslationProviderChangeEntity> page =
        NEWEST_FIRST.page(heads, limit, head -> List.of(head.getChangeSetId()), cursors);
    if (page.items().isEmpty()) {
      return page.map(head -> null);
    }

    final Map<Long, List<TranslationProviderChangeEntity>> bySave =
        changes
            .findByChangeSets(
                page.items().stream().map(TranslationProviderChangeEntity::getChangeSetId).toList())
            .stream()
            .collect(Collectors.groupingBy(TranslationProviderChangeEntity::getChangeSetId));

    return page.map(
        head ->
            new TranslationProviderChangeRecord(
                head.getChangeSetId(),
                head.getChangedAt(),
                head.getChangedBy(),
                bySave.get(head.getChangeSetId()).stream()
                    .map(TranslationProviderEntityMapper::toTranslationProviderChangeView)
                    .toList()));
  }
}
