-- The acts of the corpus folder as provisions. All three tables are replaced together when the
-- folder's hash differs from the stored one.
CREATE TABLE corpus (
    only_row  boolean     PRIMARY KEY DEFAULT true CHECK (only_row),
    hash      text        NOT NULL,
    stored_at timestamptz NOT NULL
);

CREATE TABLE act (
    key        text    PRIMARY KEY,
    position   integer NOT NULL UNIQUE,
    short_name text    NOT NULL,
    title      text    NOT NULL,
    identifier text    NOT NULL,
    version    date    NOT NULL,
    origin     text    NOT NULL,
    licence    text    NOT NULL
);

-- address is the act's key, the article and the labels below it: mica:36(1)(a).
CREATE TABLE provision (
    address       text    PRIMARY KEY,
    act           text    NOT NULL REFERENCES act (key) ON DELETE CASCADE,
    position      integer NOT NULL,
    parent        text    REFERENCES provision (address) ON DELETE CASCADE,
    kind          text    NOT NULL CHECK (kind IN ('ARTICLE', 'PARAGRAPH', 'POINT')),
    article_title text    NOT NULL,
    text          text    NOT NULL,
    opening       text    NOT NULL,
    UNIQUE (act, position),
    CHECK ((kind = 'ARTICLE') = (parent IS NULL))
);

CREATE INDEX provision_parent ON provision (parent);
