-- A run of the variant langgraph, saved step by step (docs/adr/0004). Deleting it here deletes its
-- steps too. The question is a hash: its text is in the steps. The outcome is JSON, and there once
-- the run has ended.
CREATE TABLE saved_run (
    id            text        PRIMARY KEY,
    question_hash text        NOT NULL,
    versions      text        NOT NULL,
    outcome       text,
    begun_at      timestamptz NOT NULL DEFAULT now()
);

-- The three tables of LangGraph4j's Postgres saver 1.9.15, as in its own db/migration/v2.1__init.sql.
-- The library creates none here; the two foreign keys are ours.
CREATE TABLE lg4jthread (
    thread_id        bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    thread_name      varchar(255) NOT NULL UNIQUE REFERENCES saved_run (id) ON DELETE CASCADE,
    parent_thread_id bigint,
    is_interrupted   boolean      NOT NULL DEFAULT false,
    message          text,
    created_at       timestamptz  NOT NULL DEFAULT current_timestamp
);

CREATE TABLE lg4jthreadtag (
    thread_id        bigint       PRIMARY KEY,
    thread_name      varchar(255),
    released_version integer,
    parent_thread_id bigint,
    is_released      boolean      NOT NULL DEFAULT false,
    is_error         boolean      NOT NULL DEFAULT false,
    message          text,
    created_at       timestamptz
);

CREATE TABLE lg4jcheckpoint (
    checkpoint_id        uuid         PRIMARY KEY,
    parent_checkpoint_id uuid,
    thread_id            bigint       NOT NULL REFERENCES lg4jthread (thread_id) ON DELETE CASCADE,
    node_id              varchar(255),
    next_node_id         varchar(255),
    state_data           text         NOT NULL,
    state_content_type   varchar(100) NOT NULL,
    saved_at             timestamptz  DEFAULT current_timestamp
);

CREATE INDEX lg4jcheckpoint_thread_id_saved_at ON lg4jcheckpoint (thread_id, saved_at DESC);
CREATE INDEX lg4jthreadtag_thread_name_released_version ON lg4jthreadtag (thread_name, released_version DESC);
