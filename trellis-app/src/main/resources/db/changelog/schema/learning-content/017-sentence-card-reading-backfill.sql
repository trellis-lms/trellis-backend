--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-017-sentence-card-reading-backfill
--comment: Sentence cards saved before they carried a reading take the one already stored for their
--comment: line. Only empty ones are filled, and only when the card's sentence is the line's text.
UPDATE review_card c
   SET pronunciation = l.line -> 'pieces'
  FROM video_transcript t
  JOIN video_transcript_reading r ON r.transcript_id = t.id
 CROSS JOIN LATERAL jsonb_array_elements(t.segments) WITH ORDINALITY AS s(segment, n)
  JOIN LATERAL jsonb_array_elements(r.lines) WITH ORDINALITY AS l(line, n) ON l.n = s.n
 WHERE c.transcript_id = t.id
   AND c.card_type = 'SENTENCE'
   AND c.pronunciation = '[]'
   AND CAST(s.segment ->> 'startMs' AS bigint) = c.segment_start_ms
   AND s.segment ->> 'text' = c.surface;
--rollback SELECT 1;
