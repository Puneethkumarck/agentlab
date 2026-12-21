-- One row for each request key a run holds or left unfinished (docs/adr/0004).
CREATE TABLE run_claim (
    agent       text        NOT NULL,
    request     text        NOT NULL,
    versions    text        NOT NULL,
    run_id      uuid        NOT NULL,
    lease_until timestamptz NOT NULL,
    steps       integer     NOT NULL CHECK (steps >= 0),
    tokens      bigint      NOT NULL CHECK (tokens >= 0),
    PRIMARY KEY (agent, request, versions)
);

-- The valid output of each finished stage of an unfinished run, with the model that served it.
CREATE TABLE stage_checkpoint (
    agent    text NOT NULL,
    request  text NOT NULL,
    versions text NOT NULL,
    stage    text NOT NULL,
    input    text NOT NULL,
    model    text NOT NULL,
    output   text NOT NULL,
    PRIMARY KEY (agent, request, versions, stage, input),
    FOREIGN KEY (agent, request, versions) REFERENCES run_claim ON DELETE CASCADE
);
