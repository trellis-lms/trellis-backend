package io.trellis.app.platform.infrastructure.persistence.seo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Singleton row of {@code platform_seo} ({@code id = 1}). */
@Entity
@Table(name = "platform_seo")
@Getter
@Setter
@NoArgsConstructor
public class PlatformSeoEntity {

  @Id
  @Column(name = "id", nullable = false)
  private Short id;

  @Column(name = "google_site_verification", nullable = false, length = 200)
  private String googleSiteVerification;

  @Column(name = "bing_site_verification", nullable = false, length = 200)
  private String bingSiteVerification;

  @Column(name = "extra_meta_tags", nullable = false, columnDefinition = "jsonb")
  @JdbcTypeCode(SqlTypes.JSON)
  private String extraMetaTags;

  @Column(name = "indexing_allowed", nullable = false)
  private boolean indexingAllowed;

  @Column(name = "title_vi", nullable = false, length = 70)
  private String titleVi;

  @Column(name = "description_vi", nullable = false, length = 170)
  private String descriptionVi;

  @Column(name = "title_en", nullable = false, length = 70)
  private String titleEn;

  @Column(name = "description_en", nullable = false, length = 170)
  private String descriptionEn;

  @Column(name = "title_zh", nullable = false, length = 70)
  private String titleZh;

  @Column(name = "description_zh", nullable = false, length = 170)
  private String descriptionZh;

  @Column(name = "default_share_image_url", nullable = false, length = 500)
  private String defaultShareImageUrl;

  @Column(name = "version", nullable = false)
  private long version;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "updated_by")
  private Long updatedBy;
}
