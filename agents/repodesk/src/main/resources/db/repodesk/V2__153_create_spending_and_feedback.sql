-- What screenings and answers cost, one row for each UTC day.
CREATE TABLE spending (
    day date    PRIMARY KEY,
    usd numeric NOT NULL CHECK (usd >= 0)
);

-- The one notice a channel gets on a day on which the cap was reached, and the message it answers.
CREATE TABLE cap_notice (
    day        date NOT NULL,
    channel    text NOT NULL,
    message_ts text NOT NULL,
    PRIMARY KEY (day, channel)
);

-- The thumbs on the agent's answers. The person is there so that a thumb counts once.
CREATE TABLE feedback (
    channel  text        NOT NULL,
    reply_ts text        NOT NULL,
    person   text        NOT NULL,
    thumb    text        NOT NULL CHECK (thumb IN ('UP', 'DOWN')),
    run_id   uuid        NOT NULL,
    given_at timestamptz NOT NULL,
    PRIMARY KEY (channel, reply_ts, person, thumb)
);
