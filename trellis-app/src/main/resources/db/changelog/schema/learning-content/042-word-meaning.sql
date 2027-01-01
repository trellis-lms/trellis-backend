--liquibase formatted sql

--changeset tam.nguyenthanh:learning-content-042-word-meaning
--comment: The AI's explanation of a word in one caption line, shared by every learner so that it is
--comment: paid for once. A row without an answer is the claim of the request now asking; an answer
--comment: with an empty pronunciation is asked for it again, and one made while the dictionary could
--comment: not be reached is made again, claimed_at saying when it last was.
CREATE SEQUENCE word_meaning_id_seq INCREMENT BY 1;
CREATE TABLE word_meaning (
    id              BIGINT       DEFAULT nextval('word_meaning_id_seq') PRIMARY KEY,
    word_key        VARCHAR(200) NOT NULL,
    line_hash       VARCHAR(64)  NOT NULL,
    source_language VARCHAR(16)  NOT NULL,
    target_language VARCHAR(16)  NOT NULL,
    claimed_at      TIMESTAMPTZ  NOT NULL,
    answered        BOOLEAN      NOT NULL,
    meaning         VARCHAR(500),
    word_class      VARCHAR(16),
    explanation     VARCHAR(500),
    pronunciation   VARCHAR(200),
    reading         VARCHAR(200),
    dictionary_word VARCHAR(200),
    pronunciation_source VARCHAR(16),
    dictionary_missed BOOLEAN  NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_word_meaning_key UNIQUE (word_key, line_hash, source_language, target_language),
    CONSTRAINT ck_word_meaning_answer CHECK (NOT answered OR (meaning IS NOT NULL
        AND word_class IS NOT NULL AND explanation IS NOT NULL
        AND pronunciation IS NOT NULL AND reading IS NOT NULL
        AND dictionary_word IS NOT NULL AND pronunciation_source IS NOT NULL))
);
ALTER SEQUENCE word_meaning_id_seq OWNED BY word_meaning.id;
--rollback DROP TABLE word_meaning;
