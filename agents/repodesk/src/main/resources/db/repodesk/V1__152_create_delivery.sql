-- One row for each message event Slack sent: IDs, a status and times, never text (ADR-0002).
CREATE TABLE delivery (
    channel       text        NOT NULL,
    message_ts    text        NOT NULL,
    kind          text        NOT NULL CHECK (kind IN ('MENTION', 'MESSAGE')),
    thread_ts     text,
    status        text        NOT NULL
        CHECK (status IN ('RECEIVED', 'IGNORED', 'OFFERED', 'WORKING', 'ANSWERED', 'FAILED')),
    reply_ts      text,
    run_id        uuid,
    offer_ends_at timestamptz,
    received_at   timestamptz NOT NULL,
    changed_at    timestamptz NOT NULL,
    PRIMARY KEY (channel, message_ts, kind),
    CHECK (status <> 'OFFERED' OR offer_ends_at IS NOT NULL)
);

-- The rows the agent picks up when it starts.
CREATE INDEX delivery_unfinished ON delivery (message_ts) WHERE status IN ('RECEIVED', 'WORKING');

-- Whether one of the agent's messages in a thread is already known as a reply.
CREATE INDEX delivery_reply ON delivery (channel, reply_ts) WHERE reply_ts IS NOT NULL;
