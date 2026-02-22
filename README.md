# Jobfit.Ai

A modern AI-powered job matching platform built with microservices architecture.

## 🚀 Features

- **AI-Powered Resume Analysis** - Leverages Google Gemini AI for intelligent resume processing
- **Job Matching** - Smart job recommendations based on candidate profiles
- **Real-time Updates** - WebSocket support for instant notifications
- **Secure Authentication** - JWT-based auth with OAuth2 (Google) integration
- **Microservices Architecture** - Scalable and maintainable service-oriented design

## 🏗️ Architecture

### Backend Services
- **Auth Service** - User authentication and authorization
- **Resume Service** - Resume upload, storage, and management
- **Job Service** - Job posting management
- **AI Service** - Resume processing and job matching using Gemini AI
- **API Gateway** - Single entry point for all services

### Tech Stack
- **Backend**: Java 21, Spring Boot 3.2.3, Spring Cloud
- **Frontend**: React 18, Vite, TailwindCSS
- **Database**: PostgreSQL with Flyway migrations
- **Message Queue**: Apache Kafka
- **Cache**: Redis
- **Storage**: MinIO (S3-compatible)
- **AI**: Google Gemini API

## 📋 Prerequisites

- Java 21+
- Node.js 18+
- Docker & Docker Compose
- Maven 3.8+

## 🛠️ Setup Instructions

### 1. Clone the Repository
```bash
git clone https://github.com/Aritradutta2002/Jobfit.Ai.git
cd Jobfit.Ai
```

### 2. Configure Environment Variables
```bash
cp .env.example .env
```

Edit `.env` and add your credentials:
- `GOOGLE_CLIENT_ID` - Google OAuth client ID
- `GOOGLE_CLIENT_SECRET` - Google OAuth client secret
- `GEMINI_API_KEY` - Google Gemini API key
- `JWT_SECRET` - Strong secret for JWT signing
- Other service credentials

### 3. Start Infrastructure Services
```bash
cd infra
docker-compose up -d postgres kafka zookeeper redis minio
```

### 4. Build Backend Services
```bash
cd backend
mvn clean install
```

### 5. Install Frontend Dependencies
```bash
cd frontend
npm install
```

### 6. Run the Application

#### Option A: Using Docker Compose (Recommended)
```bash
cd infra
docker-compose up
```

#### Option B: Run Services Individually
**Backend Services** (in separate terminals):
```bash
# Auth Service
cd backend/auth-service
mvn spring-boot:run

# Resume Service
cd backend/resume-service
mvn spring-boot:run

# Job Service
cd backend/job-service
mvn spring-boot:run

# AI Service
cd backend/ai-service
mvn spring-boot:run

# API Gateway
cd backend/api-gateway
mvn spring-boot:run
```

**Frontend**:
```bash
cd frontend
npm run dev
```

## 🌐 Access Points

- **Frontend**: http://localhost:5173
- **API Gateway**: http://localhost:8080
- **Auth Service**: http://localhost:8081
- **Resume Service**: http://localhost:8082
- **Job Service**: http://localhost:8083
- **AI Service**: http://localhost:8084
- **MinIO Console**: http://localhost:9001

## 📁 Project Structure

```
Jobfit.Ai/
├── backend/
│   ├── auth-service/       # Authentication & authorization
│   ├── resume-service/     # Resume management
│   ├── job-service/        # Job postings
│   ├── ai-service/         # AI processing
│   ├── api-gateway/        # API Gateway
│   └── common/             # Shared utilities
├── frontend/               # React frontend
├── infra/                  # Infrastructure configs
│   ├── docker-compose.yml
│   └── postgres/
└── .env.example           # Environment template
```

## 🔧 Development

### Building Individual Services
```bash
cd backend/<service-name>
mvn clean package
```

### Running Tests
```bash
mvn test
```

### Frontend Development
```bash
cd frontend
npm run dev      # Development server
npm run build    # Production build
npm run preview  # Preview production build
```

## 🐳 Docker

Each service includes a Dockerfile for containerization. Build and run using Docker Compose:

```bash
cd infra
docker-compose up --build
```

## 📝 API Documentation

API documentation is available at each service's `/swagger-ui.html` endpoint when running in development mode.

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 👥 Authors

- **Aritra Dutta** - [@Aritradutta2002](https://github.com/Aritradutta2002)

## 🙏 Acknowledgments

- Google Gemini AI for intelligent resume processing
- Spring Boot & Spring Cloud communities
- React and Vite teams

---

**Built with ❤️ using Spring Boot, React, and AI**
