--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-011-review-card
--comment: Review cards of the video learner (learner_id is video_learner.id; no foreign keys, ADR 0004).
--comment: A WORD card is one per learner, language and base form (card_key = the lemma) and keeps every
--comment: sentence it was met in as review_card_source rows. A SENTENCE card is one per learner, video
--comment: and normalized sentence; md5(card_key) keeps the unique index under the btree size limit for
--comment: long CJK keys. The FSRS columns are the card's schedule, owned by the server (ADR 0022);
--comment: suspended_at keeps the FSRS state, so resuming needs no saved state. version bumps on every
--comment: change and is what an answer and an edit compare. topic_choice: automatic sorting may update a
--comment: topic only WHERE topic_choice = 'AUTOMATIC'; the learner's choice, also no topic, is kept.
--comment: video_title is copied so a card names its video after the video leaves the library.
--comment: list_due is the word list's "due" order key: when the card is next asked (a bury counts), new
--comment: cards last (year 9999), so one keyset column serves that sort.
CREATE SEQUENCE review_card_id_seq INCREMENT BY 1;
CREATE TABLE review_card (
    id               BIGINT           DEFAULT nextval('review_card_id_seq') PRIMARY KEY,
    learner_id       BIGINT           NOT NULL,
    card_type        VARCHAR(16)      NOT NULL,
    language         VARCHAR(35)      NOT NULL,
    card_key         VARCHAR(1000)    NOT NULL,
    surface          VARCHAR(1000)    NOT NULL,
    meaning          VARCHAR(1000)    NOT NULL,
    note             VARCHAR(2000)    NOT NULL DEFAULT '',
    part_of_speech   VARCHAR(16),
    pronunciation    JSONB            NOT NULL DEFAULT '[]',
    search_text      VARCHAR(4000)    NOT NULL,
    topic            VARCHAR(32),
    topic_choice     VARCHAR(16)      NOT NULL DEFAULT 'AUTOMATIC',
    deck_kind        VARCHAR(16)      NOT NULL,
    youtube_video_id VARCHAR(11),
    transcript_id    BIGINT,
    segment_start_ms BIGINT,
    segment_end_ms   BIGINT,
    video_title      VARCHAR(300),
    spoken_in_video  BOOLEAN,
    state            VARCHAR(16)      NOT NULL,
    suspended_at     TIMESTAMPTZ,
    buried_until     TIMESTAMPTZ,
    due_at           TIMESTAMPTZ      NOT NULL,
    stability        DOUBLE PRECISION NOT NULL,
    difficulty       DOUBLE PRECISION NOT NULL,
    reps             INTEGER          NOT NULL,
    lapses           INTEGER          NOT NULL,
    learning_step    INTEGER          NOT NULL,
    scheduled_days   INTEGER          NOT NULL,
    last_reviewed_at TIMESTAMPTZ,
    list_due         TIMESTAMPTZ      GENERATED ALWAYS AS (
        CASE WHEN state = 'NEW' THEN to_timestamp(253402214400)
             ELSE GREATEST(due_at, buried_until) END) STORED,
    created_at       TIMESTAMPTZ      NOT NULL,
    updated_at       TIMESTAMPTZ      NOT NULL,
    version          BIGINT           NOT NULL,
    CONSTRAINT ck_review_card_type CHECK (card_type IN ('WORD', 'SENTENCE')),
    CONSTRAINT ck_review_card_state CHECK (state IN ('NEW', 'LEARNING', 'REVIEW', 'RELEARNING')),
    CONSTRAINT ck_review_card_deck CHECK (deck_kind IN ('OWN', 'VIDEO')),
    CONSTRAINT ck_review_card_topic_choice CHECK (topic_choice IN ('AUTOMATIC', 'LEARNER')),
    CONSTRAINT ck_review_card_part_of_speech CHECK (
        part_of_speech IS NULL OR part_of_speech IN ('NOUN', 'VERB', 'ADJ', 'ADV')),
    CONSTRAINT ck_review_card_topic CHECK (card_type = 'WORD' OR topic IS NULL),
    CONSTRAINT ck_review_card_sentence CHECK (
        card_type = 'WORD'
        OR (youtube_video_id IS NOT NULL AND segment_start_ms IS NOT NULL
            AND segment_end_ms IS NOT NULL)),
    CONSTRAINT ck_review_card_pronunciation CHECK (jsonb_typeof(pronunciation) = 'array'),
    CONSTRAINT ck_review_card_counts CHECK (
        reps >= 0 AND lapses >= 0 AND learning_step >= 0 AND scheduled_days >= 0)
);
ALTER SEQUENCE review_card_id_seq OWNED BY review_card.id;
CREATE UNIQUE INDEX uq_review_card_word
    ON review_card (learner_id, language, card_key) WHERE card_type = 'WORD';
CREATE UNIQUE INDEX uq_review_card_sentence
    ON review_card (learner_id, youtube_video_id, md5(card_key)) WHERE card_type = 'SENTENCE';
CREATE INDEX ix_review_card_learner_due ON review_card (learner_id, due_at, id);
CREATE INDEX ix_review_card_learner_created ON review_card (learner_id, created_at, id);
CREATE INDEX ix_review_card_learner_list_due ON review_card (learner_id, list_due, id);

-- The sentences a word card was met in; learner_id is copied so every read is scoped without
-- a join. One sentence of a video is added to a card once (the unique index).
CREATE SEQUENCE review_card_source_id_seq INCREMENT BY 1;
CREATE TABLE review_card_source (
    id               BIGINT        DEFAULT nextval('review_card_source_id_seq') PRIMARY KEY,
    card_id          BIGINT        NOT NULL,
    learner_id       BIGINT        NOT NULL,
    sentence         VARCHAR(1000) NOT NULL,
    youtube_video_id VARCHAR(11)   NOT NULL,
    transcript_id    BIGINT,
    segment_start_ms BIGINT        NOT NULL,
    segment_end_ms   BIGINT        NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL,
    CONSTRAINT uq_review_card_source UNIQUE (card_id, youtube_video_id, segment_start_ms),
    CONSTRAINT ck_review_card_source_segment CHECK (
        segment_start_ms >= 0 AND segment_end_ms > segment_start_ms)
);
ALTER SEQUENCE review_card_source_id_seq OWNED BY review_card_source.id;
CREATE INDEX ix_review_card_source_learner_video ON review_card_source (learner_id, youtube_video_id);

-- Every answer, append-only: undo sets undone_at and no other column is ever updated. card_id
-- stays when the card is deleted; card_type and word are copied so today's counts and the
-- history survive it. study_date is the 04:00 study day of the learner at write time.
-- schedule_before is what an undo restores; version_after is the card version the answer
-- produced, and an undo requires the card to be still at it. client_review_id makes a retried
-- answer one row.
CREATE SEQUENCE review_log_id_seq INCREMENT BY 1;
CREATE TABLE review_log (
    id                BIGINT        DEFAULT nextval('review_log_id_seq') PRIMARY KEY,
    learner_id        BIGINT        NOT NULL,
    card_id           BIGINT        NOT NULL,
    client_review_id  VARCHAR(64)   NOT NULL,
    card_type         VARCHAR(16)   NOT NULL,
    word              VARCHAR(1000) NOT NULL,
    rating            VARCHAR(8)    NOT NULL,
    state_before      VARCHAR(16)   NOT NULL,
    state_after       VARCHAR(16)   NOT NULL,
    reviewed_at       TIMESTAMPTZ   NOT NULL,
    study_date        DATE          NOT NULL,
    elapsed_days      NUMERIC(9, 2) NOT NULL,
    scheduled_days    INTEGER       NOT NULL,
    due_after         TIMESTAMPTZ   NOT NULL,
    duration_ms       INTEGER       NOT NULL,
    algorithm_version VARCHAR(40)   NOT NULL,
    schedule_before   JSONB         NOT NULL,
    version_after     BIGINT        NOT NULL,
    undone_at         TIMESTAMPTZ,
    CONSTRAINT ck_review_log_rating CHECK (rating IN ('AGAIN', 'HARD', 'GOOD', 'EASY')),
    CONSTRAINT ck_review_log_duration CHECK (duration_ms BETWEEN 0 AND 300000),
    CONSTRAINT ck_review_log_schedule CHECK (jsonb_typeof(schedule_before) = 'object')
);
ALTER SEQUENCE review_log_id_seq OWNED BY review_log.id;
CREATE UNIQUE INDEX uq_review_log_client ON review_log (learner_id, client_review_id);
CREATE INDEX ix_review_log_learner_time ON review_log (learner_id, reviewed_at DESC, id DESC);
CREATE INDEX ix_review_log_learner_day ON review_log (learner_id, study_date);
CREATE INDEX ix_review_log_card ON review_log (card_id, reviewed_at);
--rollback DROP TABLE review_log;
--rollback DROP TABLE review_card_source;
--rollback DROP TABLE review_card;
