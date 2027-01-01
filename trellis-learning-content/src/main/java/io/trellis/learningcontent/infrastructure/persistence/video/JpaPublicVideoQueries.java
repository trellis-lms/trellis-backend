package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.common.page.OffsetPage;
import io.trellis.learningcontent.api.dto.LengthBand;
import io.trellis.learningcontent.application.video.port.PublicVideoQueries;
import io.trellis.learningcontent.application.video.view.HiddenVideoView;
import io.trellis.learningcontent.application.video.view.PublicVideoFacetsView;
import io.trellis.learningcontent.application.video.view.PublicVideoSectionView;
import io.trellis.learningcontent.application.video.view.PublicVideoSectionsView;
import io.trellis.learningcontent.application.video.view.PublicVideoView;
import io.trellis.learningcontent.domain.video.value.PublicVideoFilter;
import io.trellis.learningcontent.domain.video.value.PublicVideoSort;
import io.trellis.learningcontent.domain.video.value.PublicVideoTopic;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Implements the public list reads as native SQL. The list is paged by number because it is ordered
 * by a count that moves while a reader pages, which a cursor could not follow any better.
 */
@Repository
@RequiredArgsConstructor
class JpaPublicVideoQueries implements PublicVideoQueries {
  /** The same condition as the partial index, so the default order is read from it. */
  private static final String LISTED =
      "s.public_transcript_id IS NOT NULL AND s.privacy = 'PUBLIC' AND s.embeddable"
          + " AND NOT s.age_restricted AND s.title IS NOT NULL AND NOT s.hidden";

  private static final String FROM_LISTED =
      " FROM video_source s JOIN video_transcript t ON t.id = s.public_transcript_id WHERE "
          + LISTED;

  private static final String SEARCH =
      " AND (unaccent(s.title) ILIKE unaccent(:search)"
          + " OR unaccent(s.channel_name) ILIKE unaccent(:search))";

  private static final String LENGTH_BAND =
      "CASE WHEN s.duration_seconds < "
          + LengthBand.MEDIUM_FROM_SECONDS
          + " THEN 'SHORT' WHEN s.duration_seconds < "
          + LengthBand.LONG_FROM_SECONDS
          + " THEN 'MEDIUM' WHEN s.duration_seconds IS NOT NULL THEN 'LONG' END";

  /** Null when the kind is unknown: such a video is under neither kind, in filter and counts. */
  private static final String KNOWN_CAPTION_KIND =
      "CASE WHEN t.track_kind_known THEN t.track_kind END";

  private static final String SELECT_ITEMS =
      "SELECT s.youtube_video_id, s.title, s.channel_name, s.duration_seconds,"
          + " t.requested_language, t.translate_to, t.track_kind, s.kind, s.topic, s.level,"
          + " s.learner_count, t.id, s.spoken_language, t.track_kind_known";

  private static final Map<PublicVideoSort, String> ORDERS =
      Map.of(
          PublicVideoSort.POPULAR, "s.learner_count DESC, s.listed_at DESC, s.id DESC",
          PublicVideoSort.NEWEST, "s.listed_at DESC, s.id DESC",
          PublicVideoSort.SHORTEST, "s.duration_seconds ASC NULLS LAST, s.id ASC");

  private static final String NO_TOPIC = " AND s.topic IS NULL";

  private static final String TO_REVIEW =
      " AND s.sort_outcome IN ('GUESSED', 'NOT_SORTABLE', 'FAILED')"
          + " AND s.topic_choice = 'AUTOMATIC'";

  /**
   * The columns of an item, then the video's place in its topic and the topic's size. Videos with
   * no topic are a group of their own, read last.
   */
  private static final String SECTIONS =
      "SELECT * FROM (%s, row_number() OVER (PARTITION BY s.topic ORDER BY %s) AS place,"
          + " COUNT(*) OVER (PARTITION BY s.topic) AS topic_count%s) ranked"
          + " WHERE place <= :perTopic ORDER BY topic IS NULL, topic_count DESC, topic, place";

  private static final int TOPIC_COUNT_COLUMN = 15;

  private static final String FACETS =
      "SELECT CASE WHEN GROUPING(language) = 0 THEN 'language'"
          + " WHEN GROUPING(kind) = 0 THEN 'kind' WHEN GROUPING(topic) = 0 THEN 'topic'"
          + " WHEN GROUPING(level) = 0 THEN 'level' WHEN GROUPING(length) = 0 THEN 'length'"
          + " ELSE 'captionKind' END,"
          + " COALESCE(language, kind, topic, level, length, caption_kind), COUNT(*)"
          + " FROM (SELECT s.spoken_language AS language, s.kind, COALESCE(s.topic, '"
          + PublicVideoTopic.OTHER
          + "') AS topic, s.level, "
          + LENGTH_BAND
          + " AS length, "
          + KNOWN_CAPTION_KIND
          + " AS caption_kind%s) listed"
          + " GROUP BY GROUPING SETS ((language), (kind), (topic), (level), (length),"
          + " (caption_kind)) ORDER BY 1, COALESCE(language, kind, topic, level, length,"
          + " caption_kind) = '"
          + PublicVideoTopic.OTHER
          + "', 3 DESC, 2";

  @PersistenceContext private EntityManager entityManager;

  @Override
  public OffsetPage<PublicVideoView> page(
      final PublicVideoFilter filter, final PublicVideoSort sort, final int page, final int size) {
    final Map<String, Object> parameters = new HashMap<>();
    final StringBuilder where = new StringBuilder(FROM_LISTED);
    search(where, parameters, filter.search());
    if (filter.language() != null) {
      where.append(" AND s.spoken_language = :language");
      parameters.put("language", filter.language().value());
    }
    equal(where, parameters, "s.kind", "kind", filter.kind());
    if (filter.topic() == PublicVideoTopic.OTHER) {
      where.append(NO_TOPIC);
    } else {
      equal(where, parameters, "s.topic", "topic", filter.topic());
    }
    equal(where, parameters, "s.level", "level", filter.level());
    equal(where, parameters, "(" + LENGTH_BAND + ")", "length", filter.length());
    equal(where, parameters, "(" + KNOWN_CAPTION_KIND + ")", "captionKind", filter.captionKind());

    final List<PublicVideoView> items =
        rows(SELECT_ITEMS + where + " ORDER BY " + ORDERS.get(sort), parameters, page, size)
            .stream()
            .map(PublicVideoRows::toPublicVideoView)
            .toList();
    return new OffsetPage<>(items, page, size, count("SELECT COUNT(*)" + where, parameters));
  }

  @Override
  public PublicVideoSectionsView sections(final PublicVideoSort sort, final int perTopic) {
    final Query query =
        entityManager.createNativeQuery(
            SECTIONS.formatted(SELECT_ITEMS, ORDERS.get(sort), FROM_LISTED));
    query.setParameter("perTopic", perTopic);
    final Map<PublicVideoTopic, List<PublicVideoView>> items = new LinkedHashMap<>();
    final Map<PublicVideoTopic, Long> counts = new HashMap<>();
    for (final Object each : query.getResultList()) {
      final Object[] row = (Object[]) each;
      final PublicVideoView video = PublicVideoRows.toPublicVideoView(row);
      final PublicVideoTopic topic = PublicVideoTopic.of(video.topic());
      items.computeIfAbsent(topic, ignored -> new ArrayList<>()).add(video);
      counts.put(topic, ((Number) row[TOPIC_COUNT_COLUMN]).longValue());
    }
    final List<PublicVideoSectionView> sections =
        items.entrySet().stream()
            .map(
                entry ->
                    new PublicVideoSectionView(
                        entry.getKey(), counts.get(entry.getKey()), entry.getValue()))
            .toList();
    return new PublicVideoSectionsView(
        count("SELECT COUNT(*)" + FROM_LISTED, Map.of()), sections, facets(null));
  }

  @Override
  public PublicVideoFacetsView facets(final String search) {
    final Map<String, Object> parameters = new HashMap<>();
    final StringBuilder where = new StringBuilder(FROM_LISTED);
    search(where, parameters, search);
    final Query query = entityManager.createNativeQuery(FACETS.formatted(where));
    parameters.forEach(query::setParameter);
    return PublicVideoRows.toFacets(query.getResultList());
  }

  @Override
  public OffsetPage<PublicVideoView> pageToReview(final int page, final int size) {
    final String where = FROM_LISTED + TO_REVIEW;
    final List<PublicVideoView> items =
        rows(SELECT_ITEMS + where + " ORDER BY s.sorted_at DESC, s.id DESC", Map.of(), page, size)
            .stream()
            .map(PublicVideoRows::toPublicVideoView)
            .toList();
    return new OffsetPage<>(items, page, size, count("SELECT COUNT(*)" + where, Map.of()));
  }

  @Override
  public OffsetPage<HiddenVideoView> pageHidden(final int page, final int size) {
    final String where = " FROM video_source s WHERE s.hidden";
    final List<HiddenVideoView> items =
        rows(
                "SELECT s.youtube_video_id, s.title, s.channel_name, s.visibility_reason,"
                    + " s.visibility_changed_at, s.learner_count"
                    + where
                    + " ORDER BY s.visibility_changed_at DESC, s.id DESC",
                Map.of(),
                page,
                size)
            .stream()
            .map(PublicVideoRows::toHiddenVideoView)
            .toList();
    return new OffsetPage<>(items, page, size, count("SELECT COUNT(*)" + where, Map.of()));
  }

  private static void search(
      final StringBuilder where, final Map<String, Object> parameters, final String search) {
    if (search == null || search.isBlank()) {
      return;
    }
    where.append(SEARCH);
    // Backslash is Postgres's default LIKE escape, so what was typed is matched as typed.
    final String typed =
        search.strip().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    parameters.put("search", "%" + typed + "%");
  }

  private static void equal(
      final StringBuilder where,
      final Map<String, Object> parameters,
      final String column,
      final String name,
      final Enum<?> value) {
    if (value == null) {
      return;
    }
    where.append(" AND ").append(column).append(" = :").append(name);
    parameters.put(name, value.name());
  }

  private List<Object[]> rows(
      final String sql, final Map<String, Object> parameters, final int page, final int size) {
    final Query query = entityManager.createNativeQuery(sql);
    parameters.forEach(query::setParameter);
    query.setFirstResult(Math.toIntExact(Math.min((long) page * size, Integer.MAX_VALUE)));
    query.setMaxResults(size);
    final List<Object[]> rows = new ArrayList<>();
    for (final Object row : query.getResultList()) {
      rows.add((Object[]) row);
    }
    return rows;
  }

  private long count(final String sql, final Map<String, Object> parameters) {
    final Query query = entityManager.createNativeQuery(sql);
    parameters.forEach(query::setParameter);
    return ((Number) query.getSingleResult()).longValue();
  }
}
