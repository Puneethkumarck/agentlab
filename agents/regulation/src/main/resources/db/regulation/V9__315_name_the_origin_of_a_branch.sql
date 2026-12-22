-- Where a branch came from: the ID of the saved run, and the step as the command counts it. No foreign
-- key: the original is older, so it is deleted first.
ALTER TABLE saved_run
    ADD COLUMN branched_from text,
    ADD COLUMN branched_at   integer;
