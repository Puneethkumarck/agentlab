-- An asking that a learner took up, by answering or by asking for the hint. An answer that is still
-- being marked when everything about the learner is deleted no longer finds its ID, and is not stored.
CREATE TABLE asking (
    id         UUID        NOT NULL UNIQUE,
    learner    VARCHAR(64) NOT NULL,
    question   TEXT        NOT NULL,
    number     INTEGER     NOT NULL CHECK (number > 0),
    hint_shown BOOLEAN     NOT NULL,
    PRIMARY KEY (learner, question, number)
);
