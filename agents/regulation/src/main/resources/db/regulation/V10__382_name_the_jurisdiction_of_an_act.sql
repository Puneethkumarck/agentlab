-- Whose law an act is, what its text is worth, and which later amendments it lacks (docs/adr/0007).
-- Acts stored before are EU and US acts, and are replaced at the next start.
ALTER TABLE act
    ADD COLUMN jurisdiction       text,
    ADD COLUMN notice             text,
    ADD COLUMN missing_amendments text[] NOT NULL DEFAULT '{}';
UPDATE act SET jurisdiction = 'European Union', notice = 'Consolidated EU texts are documentation and have no legal effect. Only the acts published in the Official Journal of the European Union are authentic.'
    WHERE format = 'CONSOLIDATED_EU_ACT';
UPDATE act SET jurisdiction = 'United States', notice = 'US public laws are shown as enacted, without later amendments.'
    WHERE format = 'US_PUBLIC_LAW';
ALTER TABLE act
    ALTER COLUMN jurisdiction SET NOT NULL,
    ALTER COLUMN notice SET NOT NULL,
    ALTER COLUMN missing_amendments DROP DEFAULT;

-- An answer saved before holds the acts it cites. One that is no JSON, or holds the character NUL,
-- which jsonb refuses, stays as it is. CASE keeps the cast from being tried on those.
UPDATE saved_run
SET outcome = jsonb_set(CAST(outcome AS jsonb), '{acts}', (
    SELECT coalesce(jsonb_agg(cited.act || CASE cited.act ->> 'format'
        WHEN 'US_PUBLIC_LAW' THEN jsonb_build_object(
            'jurisdiction', 'United States',
            'notice', 'US public laws are shown as enacted, without later amendments.',
            'missingAmendments', jsonb_build_array())
        ELSE jsonb_build_object(
            'jurisdiction', 'European Union',
            'notice', 'Consolidated EU texts are documentation and have no legal effect. Only the acts published in the Official Journal of the European Union are authentic.',
            'missingAmendments', jsonb_build_array())
        END ORDER BY cited.place), '[]')
    FROM jsonb_array_elements(CAST(outcome AS jsonb) -> 'acts') WITH ORDINALITY AS cited (act, place)))::text
WHERE CASE WHEN outcome IS JSON OBJECT AND position('\u0000' IN outcome) = 0
    THEN CAST(outcome AS jsonb) ->> 'kind' = 'answered'
    ELSE false END;
