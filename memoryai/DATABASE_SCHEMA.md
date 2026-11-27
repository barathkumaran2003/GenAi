# Database Schema

The primary schema is managed by Flyway migrations under `backend/src/main/resources/db/migration`.

Key tables:

- `users`, `refresh_tokens`
- `conversations`, `messages`, `conversation_summaries`
- `user_memories` with a 768-dimension `vector` embedding
- `documents`, `document_chunks` with 768-dimension embeddings
- `user_settings`, `feedback`, `usage_logs`

Foreign keys enforce ownership and cascade user/document/conversation deletion. User-facing resource queries include `user_id` filters. Pgvector cosine retrieval can be added using an HNSW index and `<=>` operator when the embedding provider is configured.
