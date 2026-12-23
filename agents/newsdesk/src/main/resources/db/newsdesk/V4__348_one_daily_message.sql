-- ShedLock's table: one instance at a time runs a scheduled job. Times are UTC, by the database's clock.
CREATE TABLE shedlock (
    name       varchar(64)  PRIMARY KEY,
    lock_until timestamp    NOT NULL,
    locked_at  timestamp    NOT NULL,
    locked_by  varchar(255) NOT NULL
);

-- The job sends a news day once, also when a run outlasts its lock. A refused message does not count.
CREATE UNIQUE INDEX digest_message_once_by_job ON digest_message (news_day)
    WHERE started_by = 'JOB' AND status <> 'REFUSED';
