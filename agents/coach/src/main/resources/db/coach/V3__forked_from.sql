-- The session and the turn that a fork came from.
ALTER TABLE learner_session
    ADD COLUMN forked_from       VARCHAR(255) REFERENCES learner_session (id),
    ADD COLUMN forked_after_turn INTEGER,
    ADD CONSTRAINT forked_whole CHECK ((forked_from IS NULL) = (forked_after_turn IS NULL));
