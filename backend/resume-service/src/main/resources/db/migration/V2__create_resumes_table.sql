-- V2: Create resumes table
CREATE TABLE IF NOT EXISTS resumes (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID NOT NULL,
    version          INTEGER NOT NULL DEFAULT 1,
    is_active        BOOLEAN DEFAULT true,
    file_name        VARCHAR(255),
    file_url         VARCHAR(500),
    original_text    TEXT,
    parsed_data      JSONB,
    skills           TEXT[],
    experience_years DECIMAL(4,1),
    education_level  VARCHAR(50),
    processing_status VARCHAR(30) DEFAULT 'uploaded',
    created_at       TIMESTAMPTZ DEFAULT NOW(),
    updated_at       TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_resumes_user_id ON resumes(user_id, is_active);
CREATE INDEX IF NOT EXISTS idx_resumes_skills ON resumes USING GIN(skills);
CREATE INDEX IF NOT EXISTS idx_resumes_parsed ON resumes USING GIN(parsed_data);
