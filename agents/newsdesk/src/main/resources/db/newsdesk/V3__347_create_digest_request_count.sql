-- How many digest commands each UTC day has had. Nothing about who sent them.
CREATE TABLE digest_request_count (
    utc_day  date    PRIMARY KEY,
    requests integer NOT NULL
);
