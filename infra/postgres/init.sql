-- Enable pgvector extension for AI embeddings
CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Confirmation log
DO $$ BEGIN RAISE NOTICE 'Jobfit.ai database initialized with pgvector, uuid-ossp, pg_trgm'; END $$;
