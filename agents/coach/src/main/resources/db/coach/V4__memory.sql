-- What the coach remembers of a learner. A superseded memory has an end; a deleted one is gone.
CREATE TABLE memory (
    id            UUID PRIMARY KEY,
    seq           BIGINT       NOT NULL GENERATED ALWAYS AS IDENTITY,
    learner       VARCHAR(64)  NOT NULL,
    kind          VARCHAR(16)  NOT NULL CHECK (kind IN ('FACT', 'PREFERENCE')),
    statement     VARCHAR(200) NOT NULL,
    quote         TEXT         NOT NULL,
    session_id    VARCHAR(255) NOT NULL REFERENCES learner_session (id) ON DELETE CASCADE,
    turn          INTEGER      NOT NULL,
    remembered_at TIMESTAMPTZ  NOT NULL,
    ended_at      TIMESTAMPTZ,
    superseded_by UUID REFERENCES memory (id) ON DELETE SET NULL,
    CONSTRAINT superseded_has_an_end CHECK (superseded_by IS NULL OR ended_at IS NOT NULL)
);

CREATE INDEX memory_learner ON memory (learner, seq);
