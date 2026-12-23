-- One row for each digest message sent to Slack, written before it is sent. No text and nobody's Slack ID.
CREATE TABLE digest_message (
    id               uuid        PRIMARY KEY,
    news_day         date        NOT NULL,
    channel          text        NOT NULL,
    started_by       text        NOT NULL,
    status           text        NOT NULL,
    attempts         integer     NOT NULL,
    run_id           uuid        NOT NULL,
    slack_message_id text,
    created_at       timestamptz NOT NULL,
    updated_at       timestamptz NOT NULL
);

CREATE INDEX digest_message_news_day ON digest_message (news_day);
