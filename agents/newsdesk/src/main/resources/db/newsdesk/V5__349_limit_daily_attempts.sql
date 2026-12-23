-- Failed attempts of the daily job at each news day. At the limit the day is given up.
CREATE TABLE daily_message_attempt (
    news_day date    PRIMARY KEY,
    attempts integer NOT NULL
);

-- The lines about too many gaps and about a day given up come from no run.
ALTER TABLE digest_message ALTER COLUMN run_id DROP NOT NULL;
