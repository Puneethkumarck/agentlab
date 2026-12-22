-- Whose a session is, whether it is open, and which run holds it. The turns are in ai_session_event.
CREATE TABLE learner_session (
    id          VARCHAR(255) PRIMARY KEY REFERENCES ai_session (id) ON DELETE CASCADE,
    learner     VARCHAR(64)  NOT NULL,
    opened_at   TIMESTAMPTZ  NOT NULL,
    closed_at   TIMESTAMPTZ,
    held_by     UUID,
    held_until  TIMESTAMPTZ,
    CONSTRAINT held_whole CHECK ((held_by IS NULL) = (held_until IS NULL)),
    CONSTRAINT closed_not_held CHECK (closed_at IS NULL OR held_by IS NULL)
);

-- At most one open session for each learner, also when two are opened at once.
CREATE UNIQUE INDEX learner_session_open ON learner_session (learner) WHERE closed_at IS NULL;

CREATE INDEX learner_session_learner ON learner_session (learner, opened_at);
