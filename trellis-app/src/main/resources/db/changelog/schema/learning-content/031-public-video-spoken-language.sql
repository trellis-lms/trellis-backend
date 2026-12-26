--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-031-public-video-spoken-language
--comment: The public list is grouped by the language spoken in the video, a base language subtag
--comment: (regions and scripts folded), not by the language a transcript was asked in. The sorting
--comment: worker reports it; until then only automatic captions tell, because they are in the spoken
--comment: language while a manual track can be a translation. NULL is unknown: listed, in no group.
ALTER TABLE video_source
    ADD COLUMN spoken_language VARCHAR(3);

UPDATE video_source s
   SET spoken_language = CASE chosen.language
                              WHEN 'iw' THEN 'he'
                              WHEN 'in' THEN 'id'
                              WHEN 'ji' THEN 'yi'
                              ELSE chosen.language
                         END
  FROM (SELECT DISTINCT ON (video_source_id) video_source_id,
               lower(split_part(source_language, '-', 1)) AS language
          FROM video_transcript
         WHERE status = 'READY' AND track_kind = 'GENERATED'
           AND source_language ~ '^[A-Za-z]{2,3}(-|$)'
           AND lower(split_part(source_language, '-', 1)) NOT IN ('mis', 'mul', 'und', 'zxx')
         ORDER BY video_source_id, (translate_to IS NOT NULL), id) chosen
 WHERE s.id = chosen.video_source_id;
--rollback ALTER TABLE video_source DROP COLUMN spoken_language;
