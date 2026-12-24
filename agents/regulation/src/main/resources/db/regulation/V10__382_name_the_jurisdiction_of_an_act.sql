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

-- An answer saved before holds the acts it cites. jsonb refuses the character NUL, so the
-- noncharacter FDD0, which no text holds, stands in for it on the way. What is no JSON stays as it is.
WITH saved AS MATERIALIZED (
    SELECT id, CAST(replace(outcome, '\u0000', '\ufdd0') AS jsonb) AS run
    FROM saved_run
    WHERE outcome IS JSON OBJECT
), filled AS (
    SELECT id, jsonb_set(run, '{acts}', (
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
    FROM jsonb_array_elements(run -> 'acts') WITH ORDINALITY AS cited (act, place)))::text AS outcome
    FROM saved
    WHERE run ->> 'kind' = 'answered'
)
UPDATE saved_run
SET outcome = replace(replace(filled.outcome, U&'\FDD0', '\u0000'), '\ufdd0', '\u0000')
FROM filled
WHERE saved_run.id = filled.id;
