-- One answer of a learner to a question of the course. Never changed; what follows from it is computed.
CREATE TABLE review (
    learner     VARCHAR(64) NOT NULL,
    question    TEXT        NOT NULL,
    number      INTEGER     NOT NULL CHECK (number > 0),
    rating      VARCHAR(8)  NOT NULL CHECK (rating IN ('AGAIN', 'HARD', 'GOOD')),
    reviewed_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (learner, question, number)
);
