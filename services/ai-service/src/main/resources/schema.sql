-- Vector store for semantic job matching. Run at every start; everything is IF NOT EXISTS.
CREATE EXTENSION IF NOT EXISTS vector;

-- One row per job that job seekers can see. content_hash = hash of the embedded text + model,
-- so an unchanged job is never re-embedded (saves Gemini calls).
CREATE TABLE IF NOT EXISTS job_embedding (
    job_id       BIGINT PRIMARY KEY,
    content_hash VARCHAR(64) NOT NULL,
    embedding    vector(768) NOT NULL,
    indexed_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Approximate nearest-neighbour index for cosine distance (the <=> operator).
CREATE INDEX IF NOT EXISTS job_embedding_hnsw ON job_embedding USING hnsw (embedding vector_cosine_ops);

-- Resume vectors, cached the same way: re-embedded only when the resume text changes.
CREATE TABLE IF NOT EXISTS resume_embedding (
    resume_id    BIGINT PRIMARY KEY,
    content_hash VARCHAR(64) NOT NULL,
    embedding    vector(768) NOT NULL,
    indexed_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
