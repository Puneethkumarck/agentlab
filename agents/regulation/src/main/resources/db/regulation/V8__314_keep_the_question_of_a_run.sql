-- The question as it was asked, with the acts it named, so that a saved run can be shown. Empty for a
-- run saved before: the hash stays, because such a run has nothing else to be compared by.
ALTER TABLE saved_run
    ADD COLUMN question text,
    ADD COLUMN acts     text[];
