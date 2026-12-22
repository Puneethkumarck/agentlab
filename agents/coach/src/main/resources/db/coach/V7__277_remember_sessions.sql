-- An extension exists once per database, and other agents share this one: so not in this schema.
CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public;

-- How often the episode of a closed session may still be tried. 0 when it has one, needs none, or
-- was closed before this change.
ALTER TABLE learner_session
    ADD COLUMN episode_attempts_left INTEGER NOT NULL DEFAULT 0 CHECK (episode_attempts_left >= 0),
    ADD CONSTRAINT episode_after_closing CHECK (episode_attempts_left = 0 OR closed_at IS NOT NULL);

-- What happened in a closed session. search_text is what words and embedding are made from.
CREATE TABLE episode (
    session_id  VARCHAR(255)       PRIMARY KEY REFERENCES learner_session (id) ON DELETE CASCADE,
    learner     VARCHAR(64)        NOT NULL,
    closed_at   TIMESTAMPTZ        NOT NULL,
    concepts    TEXT[]             NOT NULL,
    hard        TEXT               NOT NULL,
    next_step   TEXT               NOT NULL,
    search_text TEXT               NOT NULL,
    words       TSVECTOR           NOT NULL GENERATED ALWAYS AS (to_tsvector('english', search_text)) STORED,
    embedding   public.vector(384) NOT NULL
);

CREATE INDEX episode_learner ON episode (learner, closed_at);
