package io.trellis.platform.media.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code media_ref} (ADR 0004). */
public interface MediaRefJpaRepository extends JpaRepository<MediaRefEntity, Long> {

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM media_ref
           WHERE owner_module = :ownerModule
             AND owner_type = :ownerType
             AND owner_id = :ownerId
          """,
      nativeQuery = true)
  int deleteByOwner(
      @Param("ownerModule") String ownerModule,
      @Param("ownerType") String ownerType,
      @Param("ownerId") Long ownerId);

  @Query(value = "SELECT * FROM media_ref WHERE media_id = :mediaId", nativeQuery = true)
  List<MediaRefEntity> findByMedia(@Param("mediaId") Long mediaId);
}
