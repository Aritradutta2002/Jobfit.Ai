-- V3: Job postings table
CREATE TABLE IF NOT EXISTS job_postings (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    external_id      VARCHAR(255),
    source_platform  VARCHAR(50) DEFAULT 'themuse',
    title            VARCHAR(255) NOT NULL,
    company          VARCHAR(255) NOT NULL,
    location         VARCHAR(255),
    job_type         VARCHAR(50),
    description      TEXT,
    required_skills  TEXT[],
    experience_min   INTEGER DEFAULT 0,
    salary_min       INTEGER,
    salary_max       INTEGER,
    currency         VARCHAR(10) DEFAULT 'USD',
    apply_url        VARCHAR(1000),
    posted_date      TIMESTAMPTZ,
    expires_date     TIMESTAMPTZ,
    is_active        BOOLEAN DEFAULT true,
    dedup_hash       VARCHAR(64) UNIQUE,
    created_at       TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_jobs_posted_date ON job_postings(posted_date DESC);
CREATE INDEX IF NOT EXISTS idx_jobs_source ON job_postings(source_platform);
CREATE INDEX IF NOT EXISTS idx_jobs_active ON job_postings(is_active);
CREATE INDEX IF NOT EXISTS idx_jobs_skills ON job_postings USING GIN(required_skills);
CREATE INDEX IF NOT EXISTS idx_jobs_title_trgm ON job_postings USING GIN(title gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_jobs_company_trgm ON job_postings USING GIN(company gin_trgm_ops);

-- V4: Resume-Job match scores
CREATE TABLE IF NOT EXISTS resume_job_matches (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    resume_id        UUID NOT NULL,
    job_id           UUID REFERENCES job_postings(id) ON DELETE CASCADE,
    total_score      DECIMAL(5,2),
    skills_score     DECIMAL(5,2),
    semantic_score   DECIMAL(5,2),
    experience_score DECIMAL(5,2),
    title_score      DECIMAL(5,2),
    education_score  DECIMAL(5,2),
    skill_gaps       TEXT[],
    matched_at       TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (resume_id, job_id)
);

CREATE INDEX IF NOT EXISTS idx_matches_resume ON resume_job_matches(resume_id, total_score DESC);
CREATE INDEX IF NOT EXISTS idx_matches_high ON resume_job_matches(total_score) WHERE total_score >= 75;

-- V5: Applications
CREATE TABLE IF NOT EXISTS applications (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL,
    job_id      UUID REFERENCES job_postings(id),
    resume_id   UUID NOT NULL,
    applied_at  TIMESTAMPTZ DEFAULT NOW(),
    status      VARCHAR(30) DEFAULT 'redirected'
);

CREATE INDEX IF NOT EXISTS idx_applications_user ON applications(user_id);

-- V6: Resume improvements
CREATE TABLE IF NOT EXISTS resume_improvements (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    resume_id        UUID NOT NULL,
    job_id           UUID REFERENCES job_postings(id),
    before_score     DECIMAL(5,2),
    after_score      DECIMAL(5,2),
    improvement_data JSONB,
    created_at       TIMESTAMPTZ DEFAULT NOW()
);
