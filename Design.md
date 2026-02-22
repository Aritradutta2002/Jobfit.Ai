# 🚀 Jobfit.AI - System Design & Architecture

> **AI-Powered Job Matching Platform**  
> Enterprise-Ready • Cloud-Native • Microservices Architecture

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.3-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-blue.svg)](https://reactjs.org/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-316192.svg)](https://www.postgresql.org/)
[![Kafka](https://img.shields.io/badge/Kafka-7.5-black.svg)](https://kafka.apache.org/)

---

## 📋 Table of Contents

1. [Executive Summary](#1-executive-summary)
2. [High-Level Architecture](#2-high-level-architecture)
3. [Microservices Breakdown](#3-microservices-breakdown)
4. [Data Flow & Processing](#4-data-flow--processing)
5. [Database Architecture](#5-database-architecture)
6. [API Design](#6-api-design)
7. [AI Integration](#7-ai-integration)
8. [Scalability & Performance](#8-scalability--performance)
9. [Security Architecture](#9-security-architecture)
10. [Frontend Architecture](#10-frontend-architecture)
11. [Deployment & DevOps](#11-deployment--devops)
12. [Development Roadmap](#12-development-roadmap)

---

## 1. Executive Summary

Jobfit.AI is an **AI-powered job matching platform** that revolutionizes how job seekers find opportunities. The platform leverages **Google Gemini AI** to analyze resumes, match candidates with jobs at >=75% accuracy, and provide intelligent improvement suggestions.

### 🎯 Core Value Propositions

| Feature | Description |
|---------|-------------|
| 🤖 **AI Resume Analysis** | Google Gemini-powered parsing extracts skills, experience, education |
| 🎯 **Smart Job Matching** | Multi-dimensional scoring (skills, semantic, experience) >= 75% threshold |
| 📈 **Resume Improvement** | AI-generated suggestions with before/after score comparison |
| ✍️ **Live Editor** | In-portal resume editing with real-time re-scoring |
| 📊 **Real-time Updates** | WebSocket progress notifications during processing |
| 🔐 **Secure Auth** | JWT + Google OAuth2 + Email/Password authentication |

### 💼 Tech Stack

```
Frontend:  React 18 + Vite + TailwindCSS + Zustand
Backend:   Java 21 + Spring Boot 3.2.3 + Spring Cloud Gateway
Database:  PostgreSQL 16 (with pgvector extension)
Cache:     Redis 7
Queue:     Apache Kafka 7.5
Storage:   MinIO (S3-compatible)
AI:        Google Gemini 1.5 Flash
```

---

## 2. High-Level Architecture

The system follows a **microservices architecture** with event-driven processing for scalability and resilience.

```mermaid
graph TB
    subgraph "Client Layer"
        WEB[React SPA<br/>Port 3000]
        MOBILE[Mobile PWA<br/>Future]
    end

    subgraph "API Gateway Layer"
        GW[Spring Cloud Gateway<br/>Port 8080<br/>JWT Validation]
    end

    subgraph "Microservices Layer"
        AUTH[Auth Service<br/>Port 8081<br/>OAuth + JWT]
        RESUME[Resume Service<br/>Port 8082<br/>Upload + Storage]
        JOB[Job Service<br/>Port 8083<br/>Job Management]
        AI[AI Service<br/>Port 8084<br/>Gemini Integration]
    end

    subgraph "Data Layer"
        PG[(PostgreSQL 16<br/>with pgvector)]
        REDIS[(Redis Cache<br/>Sessions + Scores)]
        MINIO[MinIO S3<br/>File Storage]
    end

    subgraph "Message Queue"
        KAFKA[Apache Kafka<br/>Event Streaming]
    end

    WEB -->|HTTPS| GW
    MOBILE -.->|HTTPS| GW
    
    GW -->|/api/auth/**| AUTH
    GW -->|/api/resumes/**| RESUME
    GW -->|/api/jobs/**| JOB
    GW -->|/api/ai/**| AI
    GW -->|WebSocket| RESUME

    AUTH --> PG
    AUTH --> REDIS
    RESUME --> PG
    RESUME --> REDIS
    RESUME --> MINIO
    RESUME --> KAFKA
    JOB --> PG
    JOB --> KAFKA
    AI --> PG
    AI --> KAFKA
    AI -->|Gemini API| GEMINI[Google Gemini<br/>1.5 Flash]

    style WEB fill:#61dafb
    style GW fill:#6db33f
    style AUTH fill:#ff6b6b
    style RESUME fill:#4ecdc4
    style JOB fill:#95e1d3
    style AI fill:#f38181
    style PG fill:#336791
    style REDIS fill:#dc382d
    style KAFKA fill:#231f20
    style MINIO fill:#c72c48
```

### 🏗️ Architecture Principles

- ✅ **Separation of Concerns**: Each service has a single responsibility
- ✅ **Asynchronous Processing**: Kafka for resume parsing and job matching
- ✅ **Real-time Communication**: WebSocket for progress updates
- ✅ **Stateless Services**: JWT-based auth, no server-side sessions
- ✅ **Event-Driven**: Loose coupling through message queues
- ✅ **Cloud-Ready**: Docker containerization, horizontal scaling

---

## 3. Microservices Breakdown

### 📦 Service Inventory

| Service | Port | Tech Stack | Responsibilities |
|---------|------|------------|------------------|
| **API Gateway** | 8080 | Spring Cloud Gateway | Routing, JWT validation, Rate limiting, CORS |
| **Auth Service** | 8081 | Spring Boot + Security + OAuth2 | Google OAuth, JWT issuing, User management |
| **Resume Service** | 8082 | Spring Boot + MinIO + WebSocket | File upload, Storage, Real-time notifications |
| **Job Service** | 8083 | Spring Boot + JPA | Job CRUD, External API integration |
| **AI Service** | 8084 | Spring Boot + Gemini SDK | Resume parsing, Job matching, Improvement analysis |

### 🔄 Service Communication Patterns

``mermaid
sequenceDiagram
    participant Client
    participant Gateway
    participant Resume
    participant Kafka
    participant AI
    participant Job

    Client->>Gateway: POST /api/resumes/upload (JWT)
    Gateway->>Gateway: Validate JWT
    Gateway->>Resume: Forward request
    Resume->>Resume: Store file in MinIO
    Resume->>Kafka: Publish 'resume.uploaded'
    Resume-->>Client: WebSocket: "Processing..."
    Kafka->>AI: Consume event
    AI->>AI: Parse with Gemini
    AI->>Resume: Save parsed data
    AI->>Kafka: Publish 'resume.parsed'
    Kafka->>AI: Trigger matching
    AI->>Job: Fetch active jobs
    AI->>AI: Calculate match scores
    AI->>Resume: Store matches
    Resume-->>Client: WebSocket: "Complete!"
``

### 🎯 Detailed Service Responsibilities

#### 1️⃣ **Auth Service** (Port 8081)
- ✓ Google OAuth 2.0 integration (Spring Security OAuth2)
- ✓ Email/password authentication (BCrypt hashing)
- ✓ JWT token generation (RS256 asymmetric signing)
- ✓ Refresh token rotation (stored in Redis)
- ✓ User profile management

**Dependencies:** PostgreSQL, Redis  
**Database:** users table  
**Events Published:** user.registered, user.logged_in

#### 2️⃣ **Resume Service** (Port 8082)
- ✓ Multipart file upload (PDF/DOCX, max 5MB)
- ✓ MinIO S3-compatible storage
- ✓ Resume versioning (track edits over time)
- ✓ WebSocket progress notifications (STOMP protocol)
- ✓ Resume metadata CRUD operations

**Dependencies:** PostgreSQL, MinIO, Redis, Kafka  
**Database:** resumes table  
**Events Published:** resume.uploaded, resume.edited  
**Events Consumed:** resume.parsed, match.completed

#### 3️⃣ **Job Service** (Port 8083)
- ✓ Job posting CRUD operations
- ✓ External API integration (The Muse, future: LinkedIn, Indeed)
- ✓ Job deduplication by hash(title + company + location)
- ✓ Job search and filtering
- ✓ Application tracking

**Dependencies:** PostgreSQL, Kafka  
**Database:** job_postings, applications tables  
**Events Published:** job.created, job.applied

#### 4️⃣ **AI Service** (Port 8084)
- ✓ Resume parsing via Google Gemini (structured JSON extraction)
- ✓ Multi-dimensional job matching algorithm
- ✓ Match score calculation (skills, experience, semantic)
- ✓ Improvement suggestion generation
- ✓ Before/after score simulation

**Dependencies:** PostgreSQL, Kafka, Google Gemini API  
**Database:** resume_job_matches, resume_improvements tables  
**Events Consumed:** resume.uploaded, resume.parsed, job.created  
**Events Published:** resume.parsed, match.completed

---

## 4. Data Flow & Processing

### 🔄 Resume Upload & AI Processing Flow

``mermaid
flowchart TD
    A[User Uploads Resume] --> B{File Validation}
    B -->|Valid| C[Store in MinIO]
    B -->|Invalid| Z[Return Error]
    C --> D[Save metadata to DB]
    D --> E[Publish to Kafka: resume.uploaded]
    E --> F[AI Service consumes event]
    F --> G[Call Gemini API for parsing]
    G --> H[Extract: skills, experience, education]
    H --> I[Save parsed data to DB]
    I --> J[Publish: resume.parsed]
    J --> K[Trigger Job Matching]
    K --> L[Fetch active jobs]
    L --> M[Calculate match scores]
    M --> N{Score >= 75%?}
    N -->|Yes| O[Store match]
    N -->|No| P[Discard]
    O --> Q[Publish: match.completed]
    Q --> R[Send WebSocket notification]
    R --> S[User sees results]
    
    style A fill:#61dafb
    style C fill:#c72c48
    style G fill:#f38181
    style M fill:#f9ca24
    style O fill:#6ab04c
``

### 📊 AI Matching Score Calculation

| Dimension | Method | Weight |
|-----------|--------|--------|
| **Skills Match** | Keyword overlap (resume skills vs JD required skills) | 35% |
| **Experience Relevance** | Years of experience vs JD minimum requirement | 20% |
| **Semantic Similarity** | Gemini embeddings cosine similarity | 25% |
| **Title/Role Match** | Job title alignment and career progression | 10% |
| **Education Match** | Degree level and field vs JD requirements | 10% |

**Final Score** = Weighted sum of all dimensions  
**Threshold:** >= 75% passes to results  
**Display:** Percentage badge on each job card

---

## 5. Database Architecture

### 🗄️ Entity Relationship Diagram

``mermaid
erDiagram
    USERS ||--o{ RESUMES : creates
    USERS ||--o{ APPLICATIONS : applies
    RESUMES ||--o{ RESUME_JOB_MATCHES : has
    RESUMES ||--o{ RESUME_IMPROVEMENTS : receives
    JOB_POSTINGS ||--o{ RESUME_JOB_MATCHES : matches
    JOB_POSTINGS ||--o{ RESUME_IMPROVEMENTS : targets
    JOB_POSTINGS ||--o{ APPLICATIONS : receives

    USERS {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar google_id UK
        varchar full_name
        varchar profile_picture
        varchar auth_provider
        boolean is_verified
        timestamptz created_at
        timestamptz last_login
    }

    RESUMES {
        uuid id PK
        uuid user_id FK
        integer version
        boolean is_active
        varchar file_url
        text original_text
        jsonb parsed_data
        text_array skills
        decimal experience_years
        varchar education_level
        timestamptz created_at
        timestamptz updated_at
    }

    JOB_POSTINGS {
        uuid id PK
        varchar external_id
        varchar source_platform
        varchar title
        varchar company
        varchar location
        varchar job_type
        text description
        text_array required_skills
        integer experience_min
        integer salary_min
        integer salary_max
        varchar currency
        varchar apply_url
        timestamptz posted_date
        timestamptz expires_date
        boolean is_active
        varchar dedup_hash UK
        timestamptz created_at
    }

    RESUME_JOB_MATCHES {
        uuid id PK
        uuid resume_id FK
        uuid job_id FK
        decimal total_score
        decimal skills_score
        decimal semantic_score
        decimal experience_score
        decimal title_score
        decimal education_score
        text_array skill_gaps
        timestamptz matched_at
    }

    RESUME_IMPROVEMENTS {
        uuid id PK
        uuid resume_id FK
        uuid job_id FK
        decimal before_score
        decimal after_score
        jsonb improvement_data
        timestamptz created_at
    }

    APPLICATIONS {
        uuid id PK
        uuid user_id FK
        uuid job_id FK
        uuid resume_id FK
        timestamptz applied_at
        varchar status
    }
``

### 📝 Detailed Table Schemas

#### **users** - Authentication & User Management
``sql
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255),
    google_id VARCHAR(255) UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    profile_picture VARCHAR(500),
    auth_provider VARCHAR(20) NOT NULL,
    is_verified BOOLEAN DEFAULT false,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    last_login TIMESTAMPTZ
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_google_id ON users(google_id);
``

#### **resumes** - Resume Storage & Metadata
``sql
CREATE TABLE resumes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    version INTEGER NOT NULL DEFAULT 1,
    is_active BOOLEAN DEFAULT true,
    file_url VARCHAR(500),
    original_text TEXT,
    parsed_data JSONB,
    skills TEXT[],
    experience_years DECIMAL(4,1),
    education_level VARCHAR(50),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_resumes_user_active ON resumes(user_id, is_active);
CREATE INDEX idx_resumes_skills ON resumes USING GIN(skills);
CREATE INDEX idx_resumes_parsed_data ON resumes USING GIN(parsed_data);
``

#### **job_postings** - Job Listings
``sql
CREATE TABLE job_postings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    external_id VARCHAR(255),
    source_platform VARCHAR(50),
    title VARCHAR(255) NOT NULL,
    company VARCHAR(255) NOT NULL,
    location VARCHAR(255),
    job_type VARCHAR(50),
    description TEXT,
    required_skills TEXT[],
    experience_min INTEGER,
    salary_min INTEGER,
    salary_max INTEGER,
    currency VARCHAR(10),
    apply_url VARCHAR(1000) NOT NULL,
    posted_date TIMESTAMPTZ,
    expires_date TIMESTAMPTZ,
    is_active BOOLEAN DEFAULT true,
    dedup_hash VARCHAR(64) UNIQUE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_jobs_posted_date ON job_postings(posted_date DESC);
CREATE INDEX idx_jobs_platform ON job_postings(source_platform);
CREATE INDEX idx_jobs_active ON job_postings(is_active);
CREATE INDEX idx_jobs_skills ON job_postings USING GIN(required_skills);
``

#### **resume_job_matches** - AI Matching Results
``sql
CREATE TABLE resume_job_matches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    resume_id UUID REFERENCES resumes(id) ON DELETE CASCADE,
    job_id UUID REFERENCES job_postings(id) ON DELETE CASCADE,
    total_score DECIMAL(5,2),
    skills_score DECIMAL(5,2),
    semantic_score DECIMAL(5,2),
    experience_score DECIMAL(5,2),
    title_score DECIMAL(5,2),
    education_score DECIMAL(5,2),
    skill_gaps TEXT[],
    matched_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE(resume_id, job_id)
);

CREATE INDEX idx_matches_resume_score ON resume_job_matches(resume_id, total_score DESC);
CREATE INDEX idx_matches_high_scores ON resume_job_matches(total_score) WHERE total_score >= 75;
``

### 🔍 Database Optimization Strategies

| Strategy | Implementation |
|----------|----------------|
| **Indexing** | GIN indexes on JSONB and array columns for fast search |
| **Partitioning** | job_postings partitioned by posted_date (monthly) |
| **Materialized Views** | top_matched_jobs_by_user refreshed every 15 min |
| **Connection Pooling** | PgBouncer (max 200 server, 2000 client connections) |
| **Read Replicas** | 3 read replicas for all GET queries |
| **Archival** | Jobs older than 90 days moved to cold storage |

---

## 6. API Design

### 🌐 RESTful API Endpoints

#### Authentication APIs
| Endpoint | Method | Description | Auth Required |
|----------|--------|-------------|---------------|
| /api/auth/google | POST | Exchange Google OAuth code for JWT | No |
| /api/auth/register | POST | Register with email + password | No |
| /api/auth/login | POST | Login, returns JWT + refresh token | No |
| /api/auth/refresh | POST | Refresh JWT using refresh token cookie | No |
| /api/auth/logout | POST | Invalidate refresh token | Yes |

#### Resume APIs
| Endpoint | Method | Description | Auth Required |
|----------|--------|-------------|---------------|
| /api/resumes/upload | POST | Upload resume (multipart), returns resume_id | Yes |
| /api/resumes/{id} | GET | Get resume details + parsed data | Yes |
| /api/resumes/{id}/versions | GET | List all versions of a resume | Yes |
| /api/resumes/{id}/edit | PUT | Save edited resume content | Yes |
| /api/resumes/{id} | DELETE | Delete resume | Yes |

#### Job APIs
| Endpoint | Method | Description | Auth Required |
|----------|--------|-------------|---------------|
| /api/jobs/matches | GET | Get matched jobs (>=75%) for active resume | Yes |
| /api/jobs/matches?filters | GET | Filtered matches (date, score, location) | Yes |
| /api/jobs/{id} | GET | Get single job posting details | Yes |
| /api/jobs/{id}/apply | POST | Log application, return redirect URL | Yes |

#### AI APIs
| Endpoint | Method | Description | Auth Required |
|----------|--------|-------------|---------------|
| /api/ai/improvement/{resume_id}/{job_id} | GET | Get AI improvement suggestions | Yes |
| /api/ai/rescore | POST | Rescore edited resume vs target job | Yes |

#### User APIs
| Endpoint | Method | Description | Auth Required |
|----------|--------|-------------|---------------|
| /api/user/profile | GET | Get authenticated user profile | Yes |
| /api/user/applications | GET | Get user's application history | Yes |

**Rate Limiting:** 
- Standard users: 100 req/min
- AI endpoints: 10 calls/day (free tier)
- All requests via API Gateway with JWT validation

---

## 7. AI Integration

### 🤖 Google Gemini Integration Architecture

``mermaid
flowchart LR
    A[Resume Text] --> B[AI Service]
    B --> C{Gemini API}
    C --> D[Resume Parsing]
    C --> E[Job Matching]
    C --> F[Improvement Suggestions]
    
    D --> G[Structured JSON Output]
    E --> H[Match Scores]
    F --> I[Before/After Analysis]
    
    G --> J[(PostgreSQL)]
    H --> J
    I --> J
    
    style C fill:#f38181
    style J fill:#336791
``

### 📋 AI Tasks & Models

| AI Task | Model | Approach | Cost Optimization |
|---------|-------|----------|-------------------|
| **Resume Parsing** | Gemini 1.5 Flash | Structured JSON output extraction | Cache results per version |
| **Job Matching** | Gemini Embeddings | Cosine similarity scoring | Batch embed jobs, cache 24h |
| **Skill Gap Analysis** | Gemini 1.5 Flash | Prompt: Compare resume vs JD | Rate limit: 10/day free tier |
| **Improvement Suggestions** | Gemini 1.5 Pro | Few-shot learning prompts | Only on-demand requests |
| **Before/After Scoring** | Internal Algorithm | Re-run matching without save | Use cached embeddings |

### 💡 Prompt Engineering Examples

#### Resume Parsing Prompt
``
System: You are an expert resume parser. Extract data into exact JSON schema.
User: Parse this resume: [RESUME_TEXT]
Schema: {
  "skills": ["skill1", "skill2"],
  "experience": [{"role": "", "company": "", "years": 0}],
  "education": [{"degree": "", "field": "", "year": 0}],
  "certifications": [],
  "summary": "",
  "total_years_exp": 0
}
Temperature: 0.1 (deterministic)
Max tokens: 2000
``

#### Improvement Suggestion Prompt
``
System: You are a career coach. Analyze resume gaps for target role.
User: Resume: [TEXT], Target Job: [JD]
Output: {
  "skill_gaps": ["missing_skill1"],
  "sections_to_improve": [{"section": "", "suggestion": ""}],
  "suggested_keywords": [],
  "current_score": 68,
  "projected_score": 84
}
Temperature: 0.3
Max tokens: 1500
``

### 💰 AI Cost Optimization Strategies

- ✅ **Caching:** Embeddings cached in Redis (24h TTL), never regenerate
- ✅ **Batch Processing:** Batch embed new jobs using async workers
- ✅ **Fallback:** TF-IDF keyword matching if Gemini unavailable (Circuit Breaker)
- ✅ **Rate Limiting:** 10 improvement analyses/day for free tier
- ✅ **Model Selection:** Flash for parsing, Pro only for complex suggestions

---

## 8. Scalability & Performance

### 📈 Horizontal Scaling Strategy

| Component | Scaling Approach | Target Capacity |
|-----------|------------------|-----------------|
| **React Frontend** | CDN edge caching (CloudFront) | 1M+ concurrent users |
| **API Gateway** | Auto-scaling K8s pods (3-20) | 50,000 req/sec |
| **Auth Service** | Stateless JWT, Redis sessions (2-10 pods) | 10,000 logins/min |
| **Resume Service** | Horizontal pods, async S3 upload | 500 uploads/min |
| **AI Service** | Auto-scaling based on Kafka lag (5-50 pods) | 1,000 match req/min |
| **PostgreSQL** | Primary + 3 read replicas + PgBouncer | 100K queries/sec |
| **Redis** | 6-node cluster (3 primary + 3 replica) | 500K ops/sec |
| **Kafka** | 3-broker cluster, partitioned by user_id | 1M events/sec |

### ⚡ Caching Strategy

| Cache Layer | What is Cached | TTL |
|-------------|----------------|-----|
| **Browser Cache** | Static assets (JS, CSS, images) | 1 year |
| **Redis - Session** | JWT refresh tokens, user session data | 7 days |
| **Redis - Matches** | Matched job list per user per resume | 10 min |
| **Redis - Embeddings** | Resume/JD embeddings by ID+version | 24 hours |
| **Redis - Scores** | Pre-computed match scores (top 1000 jobs) | 30 min |
| **Redis - Rate Limits** | API rate limit counters (sliding window) | 60 sec |

### 📨 Kafka Event Streaming

``mermaid
graph LR
    A[resume.uploaded] --> B[AI Parser]
    B --> C[resume.parsed]
    C --> D[Job Matcher]
    D --> E[match.completed]
    E --> F[Notification Service]
    
    G[job.created] --> D
    H[resume.edited] --> I[Re-scoring Service]
    
    style A fill:#231f20,color:#fff
    style C fill:#231f20,color:#fff
    style E fill:#231f20,color:#fff
``

**Kafka Topics:**
- esume.uploaded → AI Parser Service (extracts text)
- esume.parsed → Job Matching Service (calculates scores)
- job.created → Embedding Service (batch embed new JDs)
- match.completed → Notification Service (send alerts)
- esume.edited → Re-scoring Service (async rescore)

**Configuration:**
- Replication factor: 3
- Retention: 7 days
- Partitions: 12 (scale with load)

---

## 9. Security Architecture

### 🔐 Security Implementation

| Security Domain | Implementation | Details |
|----------------|----------------|---------|
| **Authentication** | JWT RS256 signed (asymmetric) | 15-min access token, 7-day refresh token |
| **OAuth** | Google OAuth 2.0 PKCE flow | Secure authorization code exchange |
| **Authorization** | Spring Security method-level | Role-based (USER/ADMIN) with @PreAuthorize |
| **Transport Security** | TLS 1.3 enforced end-to-end | HSTS headers, certificate rotation |
| **File Security** | S3 pre-signed URLs (15-min expiry) | No public URLs, virus scan on upload |
| **Input Validation** | Bean Validation (@Valid) | File whitelist (PDF/DOCX), max 5MB |
| **SQL Injection** | JPA parameterized queries only | No raw SQL concatenation |
| **XSS Prevention** | React auto-escaping + DOMPurify | CSP headers via API Gateway |
| **Rate Limiting** | API Gateway: 100 req/min/user | IP-based throttling |
| **Data Privacy** | AES-256 encryption at rest | GDPR-compliant delete endpoint |
| **Secrets Management** | Environment variables + .env files | API keys never in code |

### 🛡️ Security Flow Diagram

``mermaid
sequenceDiagram
    participant User
    participant Gateway
    participant Auth
    participant Redis
    participant Service

    User->>Gateway: Request + JWT
    Gateway->>Gateway: Validate JWT signature
    Gateway->>Gateway: Check expiry
    alt JWT Valid
        Gateway->>Service: Forward request
        Service->>Service: Process
        Service-->>User: Response
    else JWT Expired
        Gateway->>Auth: Check refresh token
        Auth->>Redis: Validate refresh token
        Redis-->>Auth: Token valid
        Auth-->>Gateway: New JWT
        Gateway-->>User: New token + retry
    else Invalid
        Gateway-->>User: 401 Unauthorized
    end
``

---

## 10. Frontend Architecture

### ⚛️ React Application Structure

``
frontend/
├── src/
│   ├── api/              # API client (Axios)
│   ├── components/
│   │   └── ui/          # Reusable components
│   ├── pages/
│   │   ├── LandingPage.jsx
│   │   ├── DashboardPage.jsx
│   │   ├── JobMatchesPage.jsx
│   │   ├── ResumeEditorPage.jsx
│   │   ├── ImprovementPage.jsx
│   │   ├── ApplicationsPage.jsx
│   │   └── ProfilePage.jsx
│   ├── store/           # Zustand state management
│   ├── hooks/           # Custom React hooks
│   └── App.jsx
└── package.json
``

### 🎨 Key Pages & Features

| Page | Features | Tech |
|------|----------|------|
| **Landing/Login** | Google OAuth button, email/password form | OAuth2 redirect flow |
| **Dashboard** | Resume upload widget, match count, quick actions | WebSocket for progress |
| **Job Matches** | Filterable card grid, score badges, pagination | React Query for data |
| **Job Detail** | Full JD, score breakdown chart, Apply button | Recharts for visualization |
| **Improvement Panel** | Side-by-side comparison, skill gap chips | Animated score changes |
| **Resume Editor** | TipTap rich text, AI suggestions, auto-save | Real-time re-scoring |
| **Applications** | History table, dates, status, version tracking | Sortable table |
| **Profile** | Update info, change password, GDPR delete | Form validation |

### 📡 Real-Time Updates

``mermaid
sequenceDiagram
    participant User
    participant React
    participant WebSocket
    participant Backend

    User->>React: Upload Resume
    React->>Backend: POST /api/resumes/upload
    Backend-->>React: resume_id
    React->>WebSocket: Connect to /ws/progress/{resume_id}
    Backend->>WebSocket: "Uploading..."
    WebSocket-->>React: Update progress bar (20%)
    Backend->>WebSocket: "Parsing with AI..."
    WebSocket-->>React: Update progress bar (50%)
    Backend->>WebSocket: "Matching jobs..."
    WebSocket-->>React: Update progress bar (80%)
    Backend->>WebSocket: "Complete!"
    WebSocket-->>React: Update progress bar (100%)
    React->>React: Redirect to matches page
``

**Technologies:**
- WebSocket: STOMP over SockJS via Spring WebSocket
- State Management: Zustand (lightweight, no boilerplate)
- Data Fetching: React Query (auto cache invalidation)
- Forms: Controlled components with validation
- UI: TailwindCSS + Framer Motion for animations

---

## 11. Deployment & DevOps

### ☁️ Infrastructure (Docker Compose - Development)

``yaml
services:
  postgres:       # PostgreSQL 16 with pgvector
  redis:          # Redis 7 cache
  zookeeper:      # Kafka dependency
  kafka:          # Apache Kafka 7.5
  minio:          # S3-compatible storage
  
  auth-service:   # Port 8081
  resume-service: # Port 8082
  job-service:    # Port 8083
  ai-service:     # Port 8084
  api-gateway:    # Port 8080
  
  frontend:       # Port 3000 (Nginx)
``

### 🚀 Production Deployment (AWS/Cloud)

| AWS Service | Usage |
|-------------|-------|
| **EKS (Kubernetes)** | Container orchestration, auto-scaling |
| **RDS PostgreSQL** | Multi-AZ primary + 3 read replicas |
| **ElastiCache Redis** | 6-node cluster, Multi-AZ |
| **Amazon MSK (Kafka)** | Managed Kafka, 3-broker, TLS encryption |
| **S3** | Resume storage, lifecycle rules (90-day archive) |
| **CloudFront** | CDN for React app, API acceleration |
| **ALB** | Application Load Balancer, SSL termination |
| **ACM** | Auto-renewing TLS certificates |
| **CloudWatch** | Centralized logging, distributed tracing |

### 🔄 CI/CD Pipeline

``mermaid
graph LR
    A[Git Push] --> B[GitHub Actions]
    B --> C[Maven Tests]
    C --> D[Docker Build]
    D --> E[Push to Registry]
    E --> F[Deploy to K8s]
    F --> G[Health Checks]
    G --> H{Pass?}
    H -->|Yes| I[Live]
    H -->|No| J[Rollback]
    
    style A fill:#61dafb
    style I fill:#6ab04c
    style J fill:#eb4d4b
``

**Pipeline Steps:**
1. Developer pushes to GitHub
2. GitHub Actions runs: Maven tests, SonarQube scan, Trivy security scan
3. Build Docker images, tag with git SHA
4. Push to container registry (ECR/DockerHub)
5. Kubernetes rolling deployment (zero downtime)
6. Run smoke tests
7. Auto-rollback on failure

### 📊 Monitoring & Observability

- **Metrics:** Prometheus + Grafana (API latency p50/p95/p99, Kafka lag)
- **Logging:** Structured JSON logs → ELK Stack
- **Tracing:** OpenTelemetry → Jaeger (distributed tracing)
- **Alerting:** PagerDuty (error rate >1%, Kafka lag >10K)

---

## 12. Development Roadmap

### 🗓️ Implementation Phases

| Phase | Features | Timeline | Status |
|-------|----------|----------|--------|
| **Phase 1 - MVP** | Auth (Google + Email)<br/>Resume upload<br/>AI parsing<br/>Job matching (>=75%)<br/>Apply redirect | Weeks 1-8 | ✅ In Progress |
| **Phase 2 - AI Enhancement** | Improvement suggestions<br/>Before/after scoring<br/>In-portal editor<br/>Skill gap analysis | Weeks 9-16 | 🔄 Planned |
| **Phase 3 - Scale & Polish** | Kafka pipeline<br/>Redis caching<br/>Multiple job boards<br/>Performance optimization | Weeks 17-22 | 📅 Planned |
| **Phase 4 - Growth** | Email notifications<br/>Application tracking<br/>Analytics dashboard<br/>Version history | Weeks 23-28 | 📅 Planned |
| **Phase 5 - Enterprise** | Premium tiers<br/>Recruiter portal<br/>API access<br/>Multi-language support | Weeks 29+ | 💡 Future |

### 🎯 Key Technical Milestones

- ✅ **Week 2:** Auth Service + Google OAuth live
- ✅ **Week 4:** Resume upload + AI parsing end-to-end
- ✅ **Week 6:** Job matches rendering with scores
- 🔄 **Week 10:** AI improvement suggestions integrated
- 📅 **Week 14:** Before/after score animation
- 📅 **Week 18:** Kafka async pipeline live
- 📅 **Week 22:** Load tested to 10,000 concurrent users

---

## 📚 Appendix

### 🛠️ Tech Stack Summary

**Backend:**
- Java 21
- Spring Boot 3.2.3
- Spring Cloud Gateway
- Spring Security + OAuth2
- Spring Data JPA
- Flyway (DB migrations)
- Kafka (event streaming)

**Frontend:**
- React 18
- Vite (build tool)
- TailwindCSS (styling)
- Zustand (state management)
- React Query (data fetching)
- TipTap (rich text editor)
- Recharts (data visualization)

**Data & Infrastructure:**
- PostgreSQL 16 (with pgvector)
- Redis 7
- Apache Kafka 7.5
- MinIO (S3-compatible)
- Docker + Kubernetes
- Prometheus + Grafana

**AI:**
- Google Gemini 1.5 Flash
- Google Gemini 1.5 Pro

---

## 📝 Document Version

**Version:** 2.0  
**Last Updated:** February 2026  
**Status:** Active Development  
**License:** Proprietary

---

**This document covers the complete system architecture for Jobfit.AI. All design decisions prioritize scalability, AI accuracy, security, and developer maintainability.**

🚀 **Built with passion for revolutionizing job search through AI** 🚀
