-- The format says which parser reads an act and how a pinpoint in it is written. Acts stored
-- before this change are all EU acts, and are replaced at the next start.
ALTER TABLE act ADD COLUMN format text NOT NULL DEFAULT 'CONSOLIDATED_EU_ACT'
    CONSTRAINT known_format CHECK (format IN ('CONSOLIDATED_EU_ACT', 'US_PUBLIC_LAW'));
ALTER TABLE act ALTER COLUMN format DROP DEFAULT;

-- A US public law has sections, not articles, and names each level below them.
ALTER TABLE provision
    DROP CONSTRAINT provision_kind_check,
    DROP CONSTRAINT provision_check,
    ADD CONSTRAINT known_kind CHECK (kind IN ('ARTICLE', 'POINT', 'SECTION', 'SUBSECTION',
        'PARAGRAPH', 'SUBPARAGRAPH', 'CLAUSE', 'SUBCLAUSE', 'ITEM')),
    ADD CONSTRAINT whole_has_no_parent CHECK ((kind IN ('ARTICLE', 'SECTION')) = (parent IS NULL));
