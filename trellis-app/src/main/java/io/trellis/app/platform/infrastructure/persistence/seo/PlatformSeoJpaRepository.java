package io.trellis.app.platform.infrastructure.persistence.seo;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code platform_seo} (ADR 0004). */
public interface PlatformSeoJpaRepository extends JpaRepository<PlatformSeoEntity, Short> {

  @Query(
      value =
          """
          SELECT s.* FROM platform_seo s
           WHERE s.id = 1
          """,
      nativeQuery = true)
  Optional<PlatformSeoEntity> findSingleton();

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE platform_seo
             SET google_site_verification = :googleSiteVerification,
                 bing_site_verification = :bingSiteVerification,
                 extra_meta_tags = CAST(:extraMetaTags AS jsonb),
                 indexing_allowed = :indexingAllowed,
                 title_vi = :titleVi,
                 description_vi = :descriptionVi,
                 title_en = :titleEn,
                 description_en = :descriptionEn,
                 title_zh = :titleZh,
                 description_zh = :descriptionZh,
                 default_share_image_url = :defaultShareImageUrl,
                 updated_at = :updatedAt,
                 updated_by = :updatedBy,
                 version = version + 1
           WHERE id = 1
             AND version = :expectedVersion
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("googleSiteVerification") String googleSiteVerification,
      @Param("bingSiteVerification") String bingSiteVerification,
      @Param("extraMetaTags") String extraMetaTags,
      @Param("indexingAllowed") boolean indexingAllowed,
      @Param("titleVi") String titleVi,
      @Param("descriptionVi") String descriptionVi,
      @Param("titleEn") String titleEn,
      @Param("descriptionEn") String descriptionEn,
      @Param("titleZh") String titleZh,
      @Param("descriptionZh") String descriptionZh,
      @Param("defaultShareImageUrl") String defaultShareImageUrl,
      @Param("updatedAt") Instant updatedAt,
      @Param("updatedBy") Long updatedBy,
      @Param("expectedVersion") long expectedVersion);
}
