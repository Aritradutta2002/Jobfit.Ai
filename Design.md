

## JOB SEEKER PORTAL
Full-Scale System Design & Architecture Blueprint

Tech Stack: Java • Spring Boot • React.js • Tailwind CSS • PostgreSQL • OpenAI /
Gemini API
AI-Powered Resume Matching • Real-Time Job Search • Resume Improvement Engine

Version 1.0  •  Enterprise-Ready  •  Cloud-Native Architecture


## 1. Executive Summary
This document provides the complete system design, data flow architecture, and scalability blueprint for an AI-
powered Job Seeker Portal. The platform enables job seekers to upload resumes, get real-time matched job
listings with AI-powered scoring (>=75% match), receive AI-generated improvement suggestions, and apply
directly via the portal.

## Platform Core Value Propositions
✓  AI-driven resume-to-job matching with >=75% accuracy threshold
✓  Real-time job aggregation from multiple external job boards
✓  Resume improvement engine with before/after % scoring
✓  In-portal resume editor with live skill gap analysis
✓  One-click redirected application to verified job postings
✓  Google OAuth + Email/Password authentication


- High-Level System Architecture
The architecture follows a microservices pattern with an API Gateway as the central entry point. Each major
domain (auth, resume, jobs, AI engine, notifications) runs as an independent service, allowing horizontal scaling
per workload.

## 2.1 Architecture Layers

## Layer Components Technology
Client Layer React SPA, Mobile-ready PWA React.js + Tailwind CSS
API Gateway Rate limiting, Auth, Routing Spring Cloud Gateway /
## Kong
Microservices Auth, Resume, Jobs, AI, Editor Spring Boot (Java 17+)
Message Queue Async job processing Apache Kafka / RabbitMQ
AI Engine Resume parsing, matching,
scoring
OpenAI GPT-4 / Gemini Pro
Cache Layer Session, search results,
scores
## Redis Cluster
Database Layer Core data persistence PostgreSQL (+ Read
replicas)
Search Engine Full-text job/skill search Elasticsearch
Object Storage Resume PDFs, processed files AWS S3 / MinIO
CDN Static assets, UI delivery CloudFront / Cloudflare
Monitoring Metrics, logs, traces Prometheus + Grafana +
## ELK

## 2.2 Microservices Breakdown

## Microservice Responsibilities
Auth Service Google OAuth 2.0, JWT token issuance,
email+password auth, session management,
refresh tokens
Resume Service Upload handling (PDF/DOCX), text extraction,
keyword extraction, storage to S3, versioning
Job Aggregator Service Polls external APIs (LinkedIn, Indeed, Naukri
etc.), deduplication, stores to DB, real-time
updates via Kafka
AI Matching Service Vectorizes resume + JD, cosine similarity scoring,
filters >=75% matches, ranks by date and score

AI Improvement Service Analyzes skill gaps, suggests additions, computes
before/after score delta, role-specific
recommendations
Resume Editor Service Hosts live editor backend, validates edits, triggers
re-scoring on save, diffs versions
Notification Service Email/in-app alerts for new matches, sends via
SendGrid/SES, respects user preferences
Application Redirect Service Tracks apply clicks, validates job URLs are still
active, generates redirect with UTM params


- End-to-End Data Flow
## 3.1 Authentication Flow

Flow: User Login (Google OAuth & Email/Password)
Step 1:  User clicks 'Sign in with Google' → Frontend redirects to Google OAuth consent screen
Step 2:  Google returns authorization code → Auth Service exchanges for access + ID tokens
Step 3:  Auth Service validates token, creates/fetches user record in PostgreSQL
Step 4:  Auth Service issues signed JWT (access: 15min) + Refresh token (7 days) stored in Redis
Step 5:  Frontend stores JWT in memory (NOT localStorage), refresh token in httpOnly cookie
Step 6:  All API calls pass JWT in Authorization: Bearer header through API Gateway
Step 7:  API Gateway validates JWT signature + expiry before routing to microservices
Email/Password Alternative: bcrypt-hashed passwords, same JWT issuance flow from Step 4 onward

## 3.2 Resume Upload & Processing Flow

## Flow: Resume Upload → Parsing → Keyword Extraction
Step 1:  User uploads PDF/DOCX → Frontend validates file size (<5MB) and format
Step 2:  Frontend sends multipart/form-data to Resume Service via API Gateway (JWT validated)
Step 3:  Resume Service stores raw file in AWS S3, generates unique resume_id
Step 4:  Resume Service publishes 'resume.uploaded' event to Kafka topic
Step 5:  AI Parser (consumer) picks up event, extracts raw text via Apache PDFBox / Tika
Step 6:  Extracted text sent to OpenAI/Gemini with structured prompt to extract:
- Skills (technical + soft), Experience (years, roles, companies)
- Education, Certifications, Projects, Domain keywords
Step 7:  AI response parsed into ResumeProfile JSON, stored in PostgreSQL + Elasticsearch
Step 8:  Kafka event 'resume.parsed' triggers Job Matching Service automatically
Step 9:  User sees real-time progress on UI via WebSocket connection

3.3 Job Aggregation & Real-Time Search Flow

Flow: Job Data Ingestion from External Sources
Background Process (every 30 min / webhook triggered):

→ Job Aggregator polls: LinkedIn Jobs API, Indeed Publisher API, Naukri API, Glassdoor API
→ Raw job data normalized to unified JobPosting schema
→ Deduplication via hash of (company + title + location + posted_date)
→ New/updated jobs stored in PostgreSQL, indexed in Elasticsearch
→ Kafka event 'jobs.updated' triggers re-scoring for all active resumes (batch)

User-Triggered Search:
→ AI Matching Service queries Elasticsearch with resume keywords + filters
→ Results scored via vector similarity (resume embedding vs JD embedding)
→ Only jobs with score >=75% returned, sorted by: date posted (newest first) then score
→ Results cached in Redis for 10 minutes per user session
→ Filters available: Date range, Location, Job type, Salary, Industry

3.4 AI Matching Score Calculation

The matching engine uses a multi-dimensional scoring model combining semantic similarity and keyword overlap:

## Scoring Dimension Method Weight
Skills Match Keyword overlap (resume skills vs. JD
required skills)
## 35%
Experience Relevance Years of exp in related domain vs. JD
minimum requirement
## 20%
Semantic Similarity Cosine similarity of OpenAI text
embeddings (resume vs JD)
## 25%
Title / Role Match NLP entity match on job titles and career
progression
## 10%
Education Match Degree level and field vs. JD preferred
education
## 10%

Final Score = Weighted sum of all dimensions. Threshold: >=75 passes to results. Score displayed as percentage
badge on each job card.

## 3.5 Resume Improvement Engine Flow

Flow: AI Resume Improvement Analysis
Step 1:  User selects a target role/job from matched results
Step 2:  Improvement Service sends to AI (OpenAI/Gemini): Current resume text + Target JD

Step 3:  AI prompt structured to return JSON with:
- skill_gaps: [ list of missing skills for this role ]
- sections_to_improve: [ weak sections with specific guidance ]
- suggested_keywords: [ high-impact keywords to add ]
- current_score: XX%   (before improvement)
- projected_score: XX%  (if suggestions applied)
Step 4:  Frontend renders side-by-side: current weaknesses vs. improvement suggestions
Step 5:  User clicks 'Edit Resume' → opens in-portal resume editor with suggestions pre-highlighted

3.6 In-Portal Resume Editor & Re-Scoring Flow

Flow: Live Edit → Save → Re-Score → Before/After Display
Step 1:  Editor loads current resume content in rich-text editor (Quill.js / TipTap)
Step 2:  AI suggestions displayed in sidebar (skills to add, phrasing improvements)
Step 3:  User makes edits → auto-save triggers every 30 seconds (draft mode)
Step 4:  User clicks 'Analyze Improvement' → Resume Editor Service:
- Sends updated resume to AI Matching Service
- Recalculates match score for the selected role
- Returns new score + comparison delta
Step 5:  UI shows animated progress: Before Score (e.g., 68%) → After Score (e.g., 84%)
Step 6:  User saves final version → stored as new resume version in PostgreSQL (versioned)
Step 7:  New version triggers full job re-matching pipeline via Kafka event


- PostgreSQL Database Schema
## 4.1 Core Tables

Table: users
id               UUID PRIMARY KEY DEFAULT gen_random_uuid()
email            VARCHAR(255) UNIQUE NOT NULL
password_hash    VARCHAR(255)                          -- NULL for OAuth users
google_id        VARCHAR(255) UNIQUE                   -- NULL for email users
full_name        VARCHAR(255) NOT NULL
profile_picture  VARCHAR(500)
auth_provider    VARCHAR(20) NOT NULL  -- 'google' | 'email'
is_verified      BOOLEAN DEFAULT false
created_at       TIMESTAMPTZ DEFAULT NOW()
last_login       TIMESTAMPTZ
INDEX: (email), (google_id)

Table: resumes
id               UUID PRIMARY KEY
user_id          UUID REFERENCES users(id) ON DELETE CASCADE
version          INTEGER NOT NULL DEFAULT 1
is_active        BOOLEAN DEFAULT true
file_url         VARCHAR(500)    -- S3 URL
original_text    TEXT            -- raw extracted text
parsed_data      JSONB           -- structured AI-extracted data
skills           TEXT[]          -- indexed array of extracted skills
experience_years DECIMAL(4,1)
education_level  VARCHAR(50)
created_at       TIMESTAMPTZ DEFAULT NOW()
INDEX: (user_id, is_active), GIN index on skills array, GIN index on parsed_data

Table: job_postings
id               UUID PRIMARY KEY
external_id      VARCHAR(255)    -- ID from source platform

source_platform  VARCHAR(50)     -- 'linkedin' | 'indeed' | 'naukri' | ...
title            VARCHAR(255) NOT NULL
company          VARCHAR(255) NOT NULL
location         VARCHAR(255)
job_type         VARCHAR(50)     -- full-time | part-time | remote | contract
description      TEXT
required_skills  TEXT[]
experience_min   INTEGER         -- years
salary_min       INTEGER
salary_max       INTEGER
currency         VARCHAR(10)
apply_url        VARCHAR(1000) NOT NULL
posted_date      TIMESTAMPTZ
expires_date     TIMESTAMPTZ
is_active        BOOLEAN DEFAULT true
dedup_hash       VARCHAR(64) UNIQUE
created_at       TIMESTAMPTZ DEFAULT NOW()
INDEX: (posted_date DESC), (source_platform), (is_active), GIN on required_skills

Table: resume_job_matches
id               UUID PRIMARY KEY
resume_id        UUID REFERENCES resumes(id)
job_id           UUID REFERENCES job_postings(id)
total_score      DECIMAL(5,2)   -- 0.00 to 100.00
skills_score     DECIMAL(5,2)
semantic_score   DECIMAL(5,2)
experience_score DECIMAL(5,2)
title_score      DECIMAL(5,2)
education_score  DECIMAL(5,2)
skill_gaps       TEXT[]         -- missing skills
matched_at       TIMESTAMPTZ DEFAULT NOW()
UNIQUE (resume_id, job_id)
INDEX: (resume_id, total_score DESC), (total_score) WHERE total_score >= 75


Table: resume_improvements + applications
-- resume_improvements --
id               UUID PRIMARY KEY
resume_id        UUID REFERENCES resumes(id)
job_id           UUID REFERENCES job_postings(id)
before_score     DECIMAL(5,2)
after_score      DECIMAL(5,2)
improvement_data JSONB          -- AI-generated suggestions JSON
created_at       TIMESTAMPTZ

-- applications --
id               UUID PRIMARY KEY
user_id          UUID REFERENCES users(id)
job_id           UUID REFERENCES job_postings(id)
resume_id        UUID REFERENCES resumes(id)
applied_at       TIMESTAMPTZ DEFAULT NOW()
status           VARCHAR(30) DEFAULT 'redirected'


- REST API Design

## Endpoint Method Description
POST /api/auth/google POST Exchange Google OAuth code
for JWT
POST /api/auth/register POST Register with email + password
POST /api/auth/login POST Login, returns JWT + refresh
token
POST /api/auth/refresh POST Refresh JWT using refresh
token cookie
POST /api/resumes/upload POST Upload resume (multipart),
returns resume_id
GET  /api/resumes/{id} GET Get resume details + parsed
data
GET  /api/resumes/{id}/versions GET List all versions of a resume
PUT  /api/resumes/{id}/edit PUT Save edited resume content
GET  /api/jobs/matches GET Get matched jobs (>=75%) for
active resume
## GET
## /api/jobs/matches?date_from=&score_min=&location=
GET Filtered matches
GET  /api/jobs/{id} GET Get single job posting details
POST /api/jobs/{id}/apply POST Log application, return redirect
## URL
GET  /api/ai/improvement/{resume_id}/{job_id} GET Get AI improvement
suggestions
POST /api/ai/rescore POST Rescore edited resume vs
target job
GET  /api/user/profile GET Get authenticated user profile
GET  /api/user/applications GET Get user's application history

All endpoints except /auth/* require: Authorization: Bearer <JWT> header. Rate limiting applied at API Gateway:
100 req/min for standard users, 500 req/min for premium.


- AI Integration Architecture
6.1 OpenAI / Gemini API Strategy

AI Task Model & Approach
Resume Text Extraction & Parsing GPT-4o / Gemini 1.5 Pro with structured JSON
output mode. Prompt extracts skills, roles,
education into typed schema.
Embedding Generation OpenAI text-embedding-3-large (3072 dims) or
Gemini embedding-001. Stored in pgvector
extension in PostgreSQL.
Job-Resume Matching Vector cosine similarity between resume
embedding and JD embedding. Fast approximate
nearest neighbor search via pgvector.
Skill Gap Analysis GPT-4o prompt: 'Given resume [X] and job
description [Y], identify missing skills and
improvement areas. Return structured JSON.'
Resume Section Improvement GPT-4o prompt with few-shot examples of strong
vs. weak resume bullets. Role-specific
improvement tone.
Before/After Score Simulation Run matching pipeline on edited resume text
before final save. Returns projected score without
storing to DB.

6.2 AI Cost Optimization

- Cache embeddings per resume version and per job posting in Redis (TTL: 24 hours). Never regenerate if
source unchanged.
- Use cheaper models (GPT-3.5-turbo / Gemini Flash) for initial keyword extraction; GPT-4o only for final
improvement suggestions.
- Batch embedding requests for job postings using OpenAI Batch API (50% cost reduction for async
workloads).
- Implement circuit breaker (Resilience4j) for AI API calls: fallback to TF-IDF keyword matching if AI is
unavailable.
- Rate limit AI calls per user: max 10 improvement analyses per day for free tier.

## 6.3 Prompt Engineering Standards

## Resume Parsing Prompt Structure
System: 'You are an expert resume parser. Extract data into exact JSON schema provided.'
User: 'Parse this resume: [RESUME_TEXT]'
Schema: { skills: string[], experience: [{role, company, years}], education: [{degree, field}],

certifications: string[], summary: string, total_years_exp: number }
Temperature: 0.1 (deterministic), Max tokens: 2000, Format: JSON mode enforced


## 7. Scalability & Performance Design
## 7.1 Horizontal Scaling Strategy

## Component Scaling Approach Target Capacity
React Frontend CDN edge caching (Cloudflare) + S3
static hosting
1M+ concurrent users
API Gateway Auto-scaling ECS/K8s pods, 3-20
instances
50,000 req/sec
Auth Service Stateless JWT, Redis session store, 2-10
pods
10,000 logins/min
Resume Service Horizontal pods, async S3 upload, queue-
based parsing
500 uploads/min
AI Matching Service GPU-enabled pods for embedding, 5-50
instances
1,000 match req/min
Job Aggregator Scheduled cron pods, idempotent
processing
100K jobs/hour
PostgreSQL Primary + 3 read replicas + PgBouncer
connection pooling
100K queries/sec
Redis Cluster 6-node cluster (3 primary + 3 replica),
32GB RAM each
500K ops/sec
Kafka 3-broker cluster, 30-day retention,
partitioned by user_id
1M events/sec
Elasticsearch 3-node cluster for job search + skill
indexing
10K search/sec

## 7.2 Caching Strategy

Cache Layer What is Cached + TTL
Browser Cache Static assets (JS, CSS, images): 1 year via CDN
headers. React app bundle.
Redis - Session JWT refresh tokens, user session data. TTL: 7
days.
Redis - Job Matches Matched job list per user per resume. TTL: 10
minutes. Invalidated on new job ingestion.
Redis - AI Embeddings Resume embeddings by resume_id+version, JD
embeddings by job_id. TTL: 24 hours.
Redis - Match Scores Pre-computed match scores for top 1000 jobs per
active resume. TTL: 30 minutes.
Redis - Rate Limits API rate limit counters per user/IP using sliding
window. TTL: 60 seconds.

PostgreSQL Query Cache PgBouncer transaction pooling. Popular job
queries cached via materialized views.

7.3 Async Processing with Kafka

## Kafka Topics & Consumer Groups
Topic: resume.uploaded        → Consumer: AI Parser Service (1 partition per user group)
Topic: resume.parsed          → Consumer: Job Matching Service (triggers full match run)
Topic: jobs.ingested          → Consumer: AI Embedding Service (batch embeds new JDs)
Topic: jobs.updated           → Consumer: Match Invalidation Service (clears Redis cache)
Topic: match.completed        → Consumer: Notification Service (email/in-app alerts)
Topic: resume.edited          → Consumer: Re-scoring Service (async rescore on edit save)
Topic: application.clicked    → Consumer: Analytics Service (track apply clicks)
All topics: replication factor=3, retention=7 days, partitions=12 (scale with load)

## 7.4 Database Optimization

- pgvector extension for storing and querying resume/JD embeddings (1536 or 3072 dimensions). HNSW
index for sub-10ms approximate nearest neighbor search.
- Partitioned job_postings table by posted_date (monthly partitions). Automatic partition pruning for date-
filtered queries.
- Materialized view: top_matched_jobs_by_user refreshed every 15 minutes for hot users.
- PgBouncer in transaction mode: max 200 server connections, 2000 client connections pooled.
- Read replicas for all GET queries (job search, profile, match history). Primary only for writes.
- Archival: jobs older than 90 days moved to cold storage table, removed from Elasticsearch.


## 8. Security Architecture

## Security Domain Implementation
Authentication JWT RS256 signed (asymmetric), 15-min access
token, 7-day httpOnly cookie refresh token.
Google OAuth PKCE flow.
Authorization Spring Security method-level @PreAuthorize.
Users can only access own resumes/data. Role-
based (user/admin).
Transport Security TLS 1.3 enforced end-to-end. HSTS headers.
Certificate rotation via AWS ACM.
Resume File Security S3 pre-signed URLs (15-min expiry) for file
access. No direct public URLs. Virus scan via
ClamAV on upload.
Input Validation Bean Validation (@Valid) on all DTOs. File type
whitelist (PDF, DOCX only). Max file size 5MB
enforced.
SQL Injection Prevention JPA/Hibernate parameterized queries only. No
raw SQL concatenation anywhere.
XSS Prevention React auto-escaping, DOMPurify for any user
HTML content in editor. CSP headers via API
## Gateway.
Rate Limiting API Gateway: 100 req/min/user, 10 AI calls/day
free tier. IP-based throttling for unauthenticated
endpoints.
Data Privacy Resume data encrypted at rest (AES-256). PII
fields in separate encrypted columns. GDPR
delete endpoint.
Secrets Management AWS Secrets Manager for API keys (OpenAI,
Gemini). No secrets in environment variables or
code.


- Frontend Architecture (React.js + Tailwind CSS)
## 9.1 Key Pages & Components

## Page / Component Features
Landing / Login Page Google OAuth button, email+password form, JWT
storage in memory, refresh token in httpOnly
cookie
Dashboard Resume upload widget, active resume summary,
match count badge, quick action cards
Job Matches Page Filterable card grid (date, score, location, type),
match score badge, pagination, sort controls
Job Detail Modal / Page Full JD, match score breakdown donut chart, skill
match highlights, Apply button with redirect
tracking
Resume Improvement Panel Side-by-side: current resume + AI suggestions,
skill gap chips, before/after score animation
Resume Editor TipTap rich text editor, AI suggestion sidebar,
auto-save indicator, re-score button, version
history
Application History Table of applied jobs, dates, status, resume
version used
Profile Settings Update name/photo, change password,
notification preferences, delete account (GDPR)

9.2 Real-Time Updates

- WebSocket connection (STOMP over SockJS via Spring WebSocket) for resume processing progress.
- Progress states displayed: Uploading → Extracting Text → AI Parsing → Matching Jobs → Complete.
- React Query for data fetching with automatic cache invalidation and background refresh.
- Optimistic UI updates when user edits resume (show projected score change instantly, confirm on server
response).


- Deployment & DevOps
10.1 Cloud Infrastructure (AWS)

AWS Service Usage
EKS (Kubernetes) Container orchestration for all microservices.
Auto-scaling based on CPU/memory + custom
Kafka lag metric.
RDS PostgreSQL Multi-AZ primary with 3 read replicas. Automated
backups (35-day retention), point-in-time
recovery.
ElastiCache Redis 6-node cluster mode, Multi-AZ, encryption in
transit and at rest.
Amazon MSK (Kafka) Managed Kafka, 3-broker, Multi-AZ, TLS
encryption, IAM auth.
S3 Resume file storage, frontend static hosting,
lifecycle rules archive after 90 days.
CloudFront CDN for React app (S3 origin) + API acceleration.
WAF integrated for DDoS protection.
ALB Application Load Balancer with sticky sessions
disabled (stateless). SSL termination.
ACM Auto-renewing TLS certificates for all domains.
Secrets Manager Rotation-enabled secrets for DB passwords, API
keys, OAuth credentials.
CloudWatch + X-Ray Centralized logging, distributed tracing across
microservices, custom dashboards.

10.2 CI/CD Pipeline

- Developer pushes to feature branch → GitHub PR triggers GitHub Actions workflow
- Workflow runs: Maven tests (JUnit 5), integration tests, SonarQube code quality scan, Trivy container
scan
- PR merged to main → Docker images built and pushed to AWS ECR with git SHA tag
- ArgoCD detects new image tag → triggers rolling deployment to Kubernetes (zero downtime)
- Smoke tests run against staging environment → automated promotion to production on pass
- Database migrations run via Flyway before service startup (version-controlled SQL migrations)

## 10.3 Monitoring & Observability

- Metrics: Prometheus scrapes Spring Boot Actuator endpoints. Grafana dashboards for: API latency
(p50/p95/p99), job match throughput, AI API call rate and cost, Kafka consumer lag.

- Logging: Structured JSON logs (Logback) → Fluent Bit → OpenSearch (ELK). Correlation IDs
propagated across all services via MDC.
- Alerting: PagerDuty integration for: API error rate >1%, Kafka lag >10K, PostgreSQL connection pool
saturation, AI API failure rate >5%.
- Distributed Tracing: OpenTelemetry SDK in each service → Jaeger or AWS X-Ray for end-to-end request
tracing.


## 11. Development Phases & Roadmap

## Phase Features Timeline
Phase 1 - MVP Auth (Google + Email), Resume upload, Basic AI
parsing, Job matching (>=75%), Apply redirect
## Weeks 1-8
Phase 2 - AI
## Enhancement
Improvement suggestions, Before/after scoring, In-
portal editor, Skill gap analysis
## Weeks 9-16
## Phase 3 - Scale &
## Polish
Real-time Kafka pipeline, Redis caching,
Elasticsearch, Multiple job board integrations
## Weeks 17-22
## Phase 4 - Growth
## Features
Email notifications, Application tracking, Analytics
dashboard, Resume version history
## Weeks 23-28
Phase 5 - Enterprise Premium tiers, Recruiter portal, Job seeker analytics,
API access, Multi-language support
## Weeks 29+


## Key Technical Milestones
✓  Week 2:  Auth Service + Google OAuth live in dev environment
✓  Week 4:  Resume upload + AI parsing pipeline end-to-end working
✓  Week 6:  First job matches rendering in UI with score display
✓  Week 10: AI improvement suggestions integrated + editor prototype
✓  Week 14: Before/after score animation and full editor save/rescore loop
✓  Week 18: Kafka async pipeline live, Redis caching, Elasticsearch search
✓  Week 22: Load tested to 10,000 concurrent users, production deployment

This document covers the complete system architecture for the Job Seeker Portal. All design decisions prioritize scalability, AI
accuracy, security, and developer maintainability.