# MemoryAI

MemoryAI is a full-stack, persistent AI chatbot built with React, Spring Boot, PostgreSQL, pgvector, Redis, and Google Gemini.

## Features

- JWT registration/login and refresh-token sessions
- Tenant-isolated conversations and paginated message history
- Persistent long-term memory management
- Gemini chat completion with conversation and memory context
- pgvector-ready schema and configurable embedding dimensions
- Document upload endpoints and secure filename/storage isolation
- Streaming response endpoint
- Responsive chat, memory, document, analytics, and settings UI
- Docker Compose deployment

## Run locally

Prerequisites: Java 21, Maven 3.9+, Node 20+, Docker.

1. Copy the root environment template:
   ```powershell
   Copy-Item .env.example .env
   ```
2. Set `GEMINI_API_KEY`, `JWT_SECRET`, `POSTGRES_PASSWORD`, and `DB_PASSWORD` in `.env`.
3. Start infrastructure and applications:
   ```powershell
   docker compose up --build
   ```
4. Open `http://localhost`.

For local development:
```powershell
cd backend
$env:JAVA_HOME="C:\Users\Admin\.jdks\ms-21.0.10"
$env:GEMINI_API_KEY="..."
& "C:\Users\Admin\.maven\maven-3.10.2\bin\mvn.cmd" spring-boot:run

cd ../frontend
npm install
npm run dev
```

The API is available at `http://localhost:8080`, Swagger UI at `/swagger-ui.html`, and health at `/actuator/health`.

## Main API groups

- `/api/v1/auth/*` — register, login, refresh, logout, account
- `/api/v1/chat/*` — send, stream, regenerate, edit, delete
- `/api/v1/conversations/*` — create, search, archive, restore, delete, history
- `/api/v1/memory/*` — list, create, edit, search, pin, delete, clear
- `/api/v1/documents/*` — upload, list, search, delete
- `/api/v1/settings/*`, `/api/v1/analytics/*`, `/api/v1/feedback/*`

## Build and test

```powershell
cd backend
& "C:\Users\Admin\.maven\maven-3.10.2\bin\mvn.cmd" test
& "C:\Users\Admin\.maven\maven-3.10.2\bin\mvn.cmd" package
cd ../frontend
npm run build
```

The project uses environment-only secrets. Never commit `.env` or API keys.
