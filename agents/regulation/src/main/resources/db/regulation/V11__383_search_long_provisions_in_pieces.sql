-- A provision whose own words are longer than the embedding model reads, such as a table, has one
-- vector for each piece. The closest one gives its rank by meaning.
ALTER TABLE provision ADD COLUMN embeddings public.vector(384)[];
UPDATE provision SET embeddings = ARRAY[embedding] WHERE embedding IS NOT NULL;
ALTER TABLE provision
    DROP CONSTRAINT searched_by_both,
    DROP COLUMN embedding,
    ADD CONSTRAINT searched_by_both CHECK (
        (search_text IS NULL) = (embeddings IS NULL) AND cardinality(embeddings) > 0);

-- Acts of Japan are read from the Word files of its Ministry of Justice.
ALTER TABLE act
    DROP CONSTRAINT known_format,
    ADD CONSTRAINT known_format CHECK (
        format IN ('CONSOLIDATED_EU_ACT', 'US_PUBLIC_LAW', 'JAPANESE_ACT_IN_ENGLISH'));
