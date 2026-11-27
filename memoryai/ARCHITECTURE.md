# Architecture

MemoryAI is a layered modular monolith:

React/Vite -> Nginx -> Spring Security REST API -> JPA/Flyway -> PostgreSQL/pgvector

The backend packages are split by authentication, conversation, chat, memory, documents, settings, analytics, feedback, AI, security, and shared infrastructure. Gemini calls are isolated behind `GeminiService`; refresh tokens are hashed before persistence. JWT authentication uses stateless Spring Security and tenant-specific repository queries.
