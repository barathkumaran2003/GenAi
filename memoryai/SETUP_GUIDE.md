# Setup Guide

1. Install Docker or PostgreSQL/pgvector and Redis.
2. Set `GEMINI_API_KEY`, `JWT_SECRET`, `POSTGRES_PASSWORD`, and `DB_PASSWORD`.
3. Run `docker compose up --build`.
4. Browse to `http://localhost`.

Without Docker, run PostgreSQL and Redis, set backend datasource variables, then start the Spring Boot jar and Vite dev server.
