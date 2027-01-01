package io.trellis.learningcontent.infrastructure.persistence.video;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code translation_provider_setting} (ADR 0004). */
public interface TranslationProviderSettingJpaRepository
    extends JpaRepository<TranslationProviderSettingEntity, Long> {
  @Query(
      value = "SELECT s.* FROM translation_provider_setting s ORDER BY s.position, s.id",
      nativeQuery = true)
  List<TranslationProviderSettingEntity> findOrdered();

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE translation_provider_setting
             SET position = :position,
                 enabled = :enabled,
                 model = :model,
                 monthly_char_limit = :monthlyCharLimit
           WHERE provider = :provider
          """,
      nativeQuery = true)
  int update(
      @Param("provider") String provider,
      @Param("position") int position,
      @Param("enabled") boolean enabled,
      @Param("model") String model,
      @Param("monthlyCharLimit") Long monthlyCharLimit);
}
