-- The latest finished result of each request key (docs/adr/0004). A digest cites its items by number;
-- the key fixes the items, so no feed text is kept here.
CREATE TABLE stored_digest (
    request  text        NOT NULL,
    versions text        NOT NULL,
    run_id   uuid        NOT NULL,
    built_at timestamptz NOT NULL,
    outcome  text        NOT NULL CHECK (outcome IN ('ANSWERED', 'NOT_FOUND')),
    digest   jsonb,
    PRIMARY KEY (request, versions),
    CHECK ((outcome = 'ANSWERED') = (digest IS NOT NULL))
);
