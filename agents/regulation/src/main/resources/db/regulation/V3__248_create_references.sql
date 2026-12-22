-- The law's own structure, read by code: titles and chapters, references and defined terms. All
-- of it goes with its act when the corpus is replaced.
CREATE TABLE division (
    address  text    PRIMARY KEY,
    act      text    NOT NULL REFERENCES act (key) ON DELETE CASCADE,
    position integer NOT NULL,
    name     text    NOT NULL,
    heading  text    NOT NULL,
    UNIQUE (act, position)
);

-- An article of a chapter is also listed for the title around it.
CREATE TABLE division_article (
    division text NOT NULL REFERENCES division (address) ON DELETE CASCADE,
    article  text NOT NULL REFERENCES provision (address) ON DELETE CASCADE,
    PRIMARY KEY (division, article)
);

-- One row for each place a reference leads to: a list or a range has several, with one text and
-- one start in the provision's own text. A reference can lead into another act that is held.
CREATE TABLE reference (
    provision    text    NOT NULL REFERENCES provision (address) ON DELETE CASCADE,
    position     integer NOT NULL,
    starts_at    integer NOT NULL,
    text         text    NOT NULL,
    outcome      text    NOT NULL,
    to_provision text    REFERENCES provision (address) ON DELETE CASCADE,
    to_division  text    REFERENCES division (address) ON DELETE CASCADE,
    outside_act  text,
    place        text,
    PRIMARY KEY (provision, position),
    CONSTRAINT leads_where_its_outcome_says CHECK (
        CASE outcome
            WHEN 'PROVISION' THEN to_provision IS NOT NULL AND num_nonnulls(to_division, outside_act, place) = 0
            WHEN 'DIVISION' THEN to_division IS NOT NULL AND num_nonnulls(to_provision, outside_act, place) = 0
            WHEN 'OUTSIDE_ACT' THEN num_nonnulls(outside_act, place) = 2 AND num_nonnulls(to_provision, to_division) = 0
            WHEN 'ANNEX' THEN place IS NOT NULL AND num_nonnulls(to_provision, to_division, outside_act) = 0
            WHEN 'NOT_UNDERSTOOD' THEN num_nonnulls(to_provision, to_division, outside_act, place) = 0
            ELSE false
        END)
);

CREATE INDEX reference_to_provision ON reference (to_provision);
CREATE INDEX reference_to_division ON reference (to_division);

CREATE TABLE defined_term (
    act       text NOT NULL REFERENCES act (key) ON DELETE CASCADE,
    term      text NOT NULL,
    provision text NOT NULL REFERENCES provision (address) ON DELETE CASCADE,
    PRIMARY KEY (act, term, provision)
);
