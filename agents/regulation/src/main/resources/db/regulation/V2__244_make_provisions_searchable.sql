-- An extension exists once per database, and other agents share this one: so not in this schema.
CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public;

-- Empty for a provision that is not searched on its own: a point of a paragraph that is searched
-- whole, or an article with paragraphs. Rows stored before this change are replaced at the next
-- start, because the corpus hash now covers the embedding model.
ALTER TABLE provision
    ADD COLUMN search_text text,
    ADD COLUMN words       tsvector GENERATED ALWAYS AS (to_tsvector('english', search_text)) STORED,
    ADD COLUMN embedding   public.vector(384),
    ADD CONSTRAINT searched_by_both CHECK ((search_text IS NULL) = (embedding IS NULL));
