# MemoryAI Backend

## 1. Project overview

MemoryAI is a context-aware conversational API. It combines authentication, conversation history, user memories, document retrieval, and a Google Gemini language model. A client can:

- Register and sign in with email/password
- Create and manage conversations
- Send or regenerate chat messages
- Upload documents and ask questions against their content
- Store, search, pin, and clear personal memories
- Retrieve paginated message history
- Submit feedback and view basic usage analytics
- Manage profile and application settings
- Perform administrative user and health queries
- Use refresh tokens and revoke sessions through logout

This backend is written in Java 21 using Spring Boot 3.5, Spring MVC, Spring Security, Spring Data JPA, PostgreSQL, Flyway, Redis dependencies, Gemini APIs, Apache PDFBox/POI/Tika libraries, and pgvector. It exposes REST APIs under `/api/v1` and OpenAPI/Swagger documentation.

## 2. Is generative AI integrated?

Yes. `GeminiService` calls Google's Gemini `generateContent` REST API. The API key is read from `GEMINI_API_KEY`, and the model is configured with `GEMINI_MODEL`.

The backend now also contains an end-to-end Java RAG pipeline:

1. A PDF, DOCX, TXT, or Markdown document is uploaded.
2. Text is extracted from the document.
3. Text is divided into overlapping chunks.
4. Gemini creates an embedding vector for every chunk.
5. Chunk text and vectors are stored in PostgreSQL/pgvector.
6. A chat question is converted into an embedding.
7. pgvector performs cosine-similarity search over the user's document chunks.
8. The best chunks are inserted into the Gemini prompt as source-grounded context.
9. Gemini produces the final answer and the response includes source filenames.

If no Gemini key is configured, chat, document ingestion, and document retrieval return clear configuration/service errors rather than pretending the pipeline succeeded.

## 3. Technology stack

| Technology | Purpose |
|---|---|
| Java 21 | Application runtime and implementation language |
| Spring Boot 3.5.7 | REST application, dependency injection, configuration, Actuator |
| Spring MVC | HTTP controllers and JSON serialization |
| Spring Security | Authentication and authorization |
| Spring Data JPA/Hibernate | PostgreSQL entity persistence |
| PostgreSQL | Primary relational data store |
| pgvector | 768-dimensional vector storage and similarity search |
| Flyway | Repeatable database schema migrations |
| BCrypt | Password hashing |
| JJWT | Access-token creation and verification |
| Google Gemini REST API | Text generation and embeddings |
| WebClient | HTTP integration with Gemini |
| PDFBox | PDF text extraction |
| Apache POI | DOCX text extraction |
| Tika/POI dependencies | Document-format support and future ingestion expansion |
| Redis starter | Configured infrastructure for caching/rate limiting in future work |
| Bucket4j | Configured dependency for future rate limiting |
| SpringDoc | Swagger/OpenAPI documentation |

## 4. Project structure and package responsibilities

```text
src/main/java/com/memoryai/
├── MemoryAiApplication.java
├── ai/
├── auth/
├── security/
├── user/
├── chat/
├── conversation/
├── memory/
├── document/
├── feedback/
├── analytics/
├── settings/
├── admin/
└── common/
```

### `com.memoryai`

#### `MemoryAiApplication.java`
- Starts Spring Boot.
- Enables asynchronous processing with `@EnableAsync`.
- Bootstraps component, repository, controller, and configuration scanning.

### `com.memoryai.ai`

#### `GeminiService.java`
- Calls Gemini `generateContent`.
- Adds a system instruction and the assembled context.
- Uses a 60-second blocking WebClient timeout.
- Extracts text from the first returned candidate.
- Returns a configuration message when no API key exists.

#### `EmbeddingService.java`
- Calls Gemini `embedContent`.
- Generates a vector for document chunks and search questions.
- Validates that the returned vector has the configured 768 dimensions.

#### `RagService.java`
- Extracts text from PDF, DOCX, TXT, or Markdown content.
- Normalizes whitespace.
- Creates chunks of approximately 1,200 characters with 150-character overlap.
- Generates embeddings.
- Inserts chunks and vectors into PostgreSQL.
- Performs pgvector cosine-similarity search for a user's documents.

### `com.memoryai.auth`

#### `AuthController.java`
- Implements register, login, refresh, logout, password placeholders, and current-user lookup.
- Generates access/refresh token pairs.
- Stores only a SHA-256 hash of refresh tokens.

#### `AuthDtos.java`
- Defines validated request records and the authentication response record.

#### `RefreshToken.java`
- JPA entity representing refresh-token metadata: owner, hash, expiry, revocation time, and creation time.

#### `RefreshTokenRepository.java`
- Finds refresh tokens by their stored hash.

### `com.memoryai.security`

#### `SecurityConfig.java`
- Defines the security filter chain.
- Disables CSRF and enables CORS.
- Uses stateless sessions.
- Exposes auth, health, Swagger, and API documentation publicly.
- Requires authentication for all remaining endpoints.
- Provides BCrypt and CORS beans.

#### `JwtFilter.java`
- Executes once per request.
- Reads `Authorization: Bearer <token>`.
- Resolves the email and database role.
- Creates a Spring Security authentication object.

#### `JwtService.java`
- Creates signed 15-minute JWT access tokens.
- Stores email as the subject and UID/role as claims.
- Verifies signatures and reads token claims.

### `com.memoryai.user`

#### `User.java`
- JPA entity for registered users.
- Stores name, unique email, BCrypt password hash, role, status, and timestamps.

#### `UserRepository.java`
- Spring Data repository for email lookup and duplicate-email checks.

### `com.memoryai.chat`

#### `ChatController.java`
- Main conversational controller.
- Resolves the authenticated user.
- Creates or loads conversations.
- Saves user and assistant messages.
- Builds context from:
  - The latest 20 messages
  - The conversation summary, when available
  - The first eight active user memories
  - Relevant pgvector document chunks
- Calls Gemini and returns usage/message metadata.
- Implements message edit/delete and regeneration placeholders.

### `com.memoryai.conversation`

#### `ConversationController.java`
- Creates, lists, searches, updates, archives, restores, soft-deletes, and retrieves conversations.
- Returns paginated chronological message history.

#### `Conversation.java`
- JPA entity for title, summary, status, owner, pinned/deleted flags, and timestamps.

#### `ConversationRepository.java`
- Derived JPA queries for owner filtering and title search.

#### `Message.java`
- JPA entity for role, content, token information, model, latency, owner, and timestamp.

#### `MessageRepository.java`
- Queries message history and latest context messages.

### `com.memoryai.memory`

#### `MemoryController.java`
- Implements memory CRUD, clear, search, pin/unpin, and settings placeholders.
- Soft-deletes records instead of permanently removing rows.

#### `UserMemory.java`
- JPA entity for a persistent memory fact, type, scores, source conversation, pin/active/deletion flags, and timestamps.

#### `UserMemoryRepository.java`
- Provides paginated and active-memory queries.

### `com.memoryai.document`

#### `DocumentController.java`
- Validates file size and supported extensions.
- Stores files under `uploads/{userId}/`.
- Saves document metadata.
- Calls `RagService` for extraction, chunking, embedding, and vector persistence.
- Supports list, get, delete, and filename search.

#### `DocumentEntity.java`
- JPA entity for document metadata and physical storage path.

#### `DocumentRepository.java`
- Finds user-owned documents and supports paginated listing.

### `com.memoryai.feedback`

#### `FeedbackController.java`
- Accepts and lists feedback.
- Current implementation stores feedback in process memory, not PostgreSQL.

### `com.memoryai.analytics`

#### `AnalyticsController.java`
- Reports conversation and memory counts.
- Token and performance numbers are currently placeholders.

### `com.memoryai.settings`

#### `SettingsController.java`
- Returns default profile/settings values and echoes PUT requests.
- PUT data is not currently persisted.

### `com.memoryai.admin`

#### `AdminController.java`
- Requires `ROLE_ADMIN` using `@PreAuthorize`.
- Lists users, reports registered-user count, and reports a fixed system status.

### `com.memoryai.common`

#### `ApiException.java`
- Carries an HTTP status and public error message.

#### `GlobalExceptionHandler.java`
- Converts API exceptions and validation failures into JSON error responses.

## 5. Database migrations

### `V1__initial.sql`
Creates:

- `users`
- `refresh_tokens`
- `conversations`
- `messages`
- `user_memories` with a 768-dimensional `embedding` column

It enables PostgreSQL `vector` support and adds core indexes.

### `V2__remaining.sql`
Creates:

- `conversation_summaries`
- `documents`
- `document_chunks` with 768-dimensional embeddings
- `user_settings`
- `feedback`
- `usage_logs`

The database intentionally has these columns for future analytics and complete RAG/settings persistence.

## 6. End-to-end RAG pipeline

### Document ingestion

`POST /api/v1/documents/upload` receives a multipart file. It:

1. Rejects empty files or files larger than 20 MB.
2. Accepts `.pdf`, `.docx`, `.txt`, and `.md` filenames.
3. Generates a collision-resistant physical filename.
4. Copies the file to `uploads/<UUID>/`.
5. Creates a `documents` database row.
6. Sets status to `PROCESSING`, then `PROCESSED` or `FAILED`.

### Text extraction

- PDF: PDFBox `PDFTextStripper`
- DOCX: Apache POI `XWPFDocument`
- TXT/Markdown: UTF-8 text

### Chunking

`RagService` normalizes whitespace and creates chunks around 1,200 characters. Adjacent chunks overlap by 150 characters so sentences or facts crossing a boundary are less likely to be lost.

Each chunk is inserted into `document_chunks` with:

- Unique chunk ID
- Document ID
- User ID
- Chunk text
- Vector embedding
- Chunk index
- Creation timestamp

### Embedding

The embedding request uses:

- `GEMINI_EMBEDDING_MODEL`, default `text-embedding-004`
- `VECTOR_DIMENSIONS`, default `768`
- Gemini `embedContent`

The dimensions must match the PostgreSQL `vector(768)` schema.

### Vector database

PostgreSQL with the pgvector extension serves as the vector database. SQL rows store chunk vectors alongside document metadata. Search is constrained to `document_chunks.user_id`, preventing cross-user retrieval.

### Retrieval

At chat time:

1. The user's question is embedded.
2. The backend executes a PostgreSQL cosine-similarity query:
   `embedding <=> query_embedding`
3. The eight closest chunks for that user are returned.
4. Filename and chunk text are assembled in the prompt.
5. Source filenames are returned in `ChatResponse.sources`.

Cosine similarity is executed by pgvector inside PostgreSQL rather than loaded all into application memory.

### Final LLM response

The prompt supplied to Gemini contains:

- MemoryAI system instruction
- Recent conversation summary/history
- Active user memories
- Retrieved document chunks with source filenames
- The current user question

Gemini produces the final answer. The assistant message and response latency are then persisted.

## 7. Request flow

### Registration flow

```text
Client
  -> POST /api/v1/auth/register
  -> validate request
  -> BCrypt-hash password
  -> insert users row
  -> generate refresh token
  -> hash/store refresh token
  -> generate JWT access token
  -> return tokens and profile
```

### Authenticated chat flow

```text
Client
  -> POST /api/v1/chat/send
  -> JWT filter validates bearer token
  -> database resolves user
  -> create/load conversation
  -> save user message
  -> load recent message history
  -> load active memories
  -> embed question
  -> perform pgvector similarity search
  -> assemble RAG context
  -> call Gemini generateContent
  -> save assistant message
  -> update conversation timestamps
  -> return answer/sources/usage
```

### Document flow

```text
Client
  -> multipart upload
  -> validate file
  -> store file
  -> create document row
  -> extract text
  -> split text into chunks
  -> embed each chunk
  -> insert pgvector records
  -> mark PROCESSED
```

## 8. Complete endpoint reference

All endpoints below require authentication except the auth, health, Swagger, and API-documentation endpoints.

### Authentication

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/auth/register` | Create a user and issue tokens |
| POST | `/api/v1/auth/login` | Validate credentials and issue tokens |
| POST | `/api/v1/auth/refresh` | Rotate a valid refresh token |
| POST | `/api/v1/auth/logout` | Revoke a refresh token |
| POST | `/api/v1/auth/forgot-password` | Placeholder accepted response |
| POST | `/api/v1/auth/reset-password` | Placeholder accepted response |
| GET | `/api/v1/auth/me` | Return the current user profile |

### Chat

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/chat/send` | Generate and persist a complete response |
| POST | `/api/v1/chat/stream` | SSE-style one-event wrapper; not incremental streaming yet |
| POST | `/api/v1/chat/regenerate/{messageId}` | Generate a new generic response for an owned message |
| PUT | `/api/v1/chat/messages/{messageId}` | Edit an owned message |
| DELETE | `/api/v1/chat/messages/{messageId}` | Delete an owned message |
| POST | `/api/v1/chat/stop` | Placeholder accepted response |

### Conversations

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/conversations` | Create a conversation |
| GET | `/api/v1/conversations` | List active conversations |
| GET | `/api/v1/conversations/search?q=` | Search by title |
| GET | `/api/v1/conversations/{id}` | Retrieve a conversation |
| PUT | `/api/v1/conversations/{id}` | Rename a conversation |
| POST | `/api/v1/conversations/{id}/archive` | Set status to `ARCHIVED` |
| POST | `/api/v1/conversations/{id}/restore` | Restore a deleted conversation |
| DELETE | `/api/v1/conversations/{id}` | Soft-delete a conversation |
| GET | `/api/v1/conversations/{id}/messages` | Retrieve paginated message history |

### Memories

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/memory` | Paginated memory list |
| GET | `/api/v1/memory/{id}` | Retrieve a memory |
| POST | `/api/v1/memory` | Create a memory |
| PUT | `/api/v1/memory/{id}` | Update a memory |
| DELETE | `/api/v1/memory/{id}` | Soft-delete a memory |
| POST | `/api/v1/memory/search?q=` | Search memory values |
| POST | `/api/v1/memory/{id}/pin` | Toggle pinned status |
| DELETE | `/api/v1/memory` | Soft-delete all active memories |
| GET | `/api/v1/memory/settings` | Read fixed memory settings |
| PUT | `/api/v1/memory/settings` | Echo settings request; persistence pending |

### Documents

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/documents/upload` | Store and ingest a supported document |
| GET | `/api/v1/documents` | List paginated document metadata |
| GET | `/api/v1/documents/{id}` | Retrieve one document |
| DELETE | `/api/v1/documents/{id}` | Delete file, metadata, and cascade chunks |
| POST | `/api/v1/documents/search?q=` | Search filenames |

### Settings and feedback

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/settings` | Return profile and default settings |
| PUT | `/api/v1/settings` | Echo general settings |
| PUT | `/api/v1/settings/ai` | Echo AI settings |
| PUT | `/api/v1/settings/privacy` | Echo privacy settings |
| POST | `/api/v1/feedback` | Add feedback to process memory |
| GET | `/api/v1/feedback` | List process-memory feedback |

### Analytics

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/analytics/usage` | Report conversation/memory counts |
| GET | `/api/v1/analytics/tokens` | Token counters; currently placeholder |
| GET | `/api/v1/analytics/performance` | Latency/success metrics; currently placeholder |

### Admin

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/admin/users` | List users (`ADMIN` only) |
| GET | `/api/v1/admin/usage` | Registered-user count (`ADMIN` only) |
| GET | `/api/v1/admin/system-health` | Fixed health response (`ADMIN` only) |

### Infrastructure

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/actuator/health` | Public application health |
| GET | `/actuator/info` | Public application info |
| GET | `/actuator/metrics` | Public metrics |
| GET | `/v3/api-docs/**` | Public OpenAPI JSON |
| GET | `/swagger-ui.html` | Public Swagger UI |

## 9. Configuration

### Required external services

- PostgreSQL database with the `vector` extension
- Google Gemini API key
- Redis, if Redis-backed features are later enabled

### Environment variables

| Variable | Default | Purpose |
|---|---|---|
| `BACKEND_PORT` | `8080` | HTTP port |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/memoryai` | PostgreSQL JDBC URL |
| `DATABASE_USERNAME` | `postgres` | Database user |
| `DATABASE_PASSWORD` | `billing` | Database password |
| `REDIS_HOST` | `localhost` | Redis hostname |
| `REDIS_PORT` | `6379` | Redis port |
| `JWT_SECRET` | development secret | JWT signing key; replace in production |
| `FRONTEND_URL` | `http://localhost:5173` | Allowed CORS origin |
| `GEMINI_API_KEY` | empty | Enables Gemini generation and embeddings |
| `GEMINI_MODEL` | `gemini-3.5-flash-lite` | Generation model |
| `GEMINI_EMBEDDING_MODEL` | `text-embedding-004` | Embedding model |
| `GEMINI_TIMEOUT_SECONDS` | `60` | Intended timeout configuration |
| `VECTOR_DIMENSIONS` | `768` | Vector width |

Never commit real API keys or production database passwords.

## 10. Run locally

1. Start PostgreSQL and enable pgvector:

```sql
CREATE EXTENSION IF NOT EXISTS vector;
```

2. Create the database:

```sql
CREATE DATABASE memoryai;
```

3. Set environment variables:

```powershell
$env:GEMINI_API_KEY="your-key"
$env:DATABASE_URL="jdbc:postgresql://localhost:5432/memoryai"
$env:DATABASE_USERNAME="postgres"
$env:DATABASE_PASSWORD="your-password"
$env:JWT_SECRET="a-production-secret-at-least-32-characters"
```

4. Run:

```powershell
java -jar target/memoryai-backend-1.0.0.jar
```

Or build and run with a Maven installation:

```powershell
mvn spring-boot:run
```

## 11. Docker

Build:

```powershell
docker build -t memoryai-backend .
```

Run:

```powershell
docker run --rm -p 8080:8080 `
  -e DATABASE_URL="jdbc:postgresql://host.docker.internal:5432/memoryai" `
  -e DATABASE_USERNAME="postgres" `
  -e DATABASE_PASSWORD="password" `
  -e JWT_SECRET="a-production-secret-at-least-32-characters" `
  -e GEMINI_API_KEY="your-key" `
  memoryai-backend
```

## 12. Security behavior

- Passwords use BCrypt.
- Access tokens expire after 15 minutes.
- Refresh tokens expire after 30 days and are stored only by SHA-256 hash.
- Refreshing revokes the previous refresh token.
- Protected resources verify that IDs belong to the authenticated user's UUID.
- Conversations, memories, documents, and messages use owner checks.
- RAG search explicitly filters by authenticated `user_id`.
- CORS allows only the configured frontend origin.
- CORS credentials are enabled.
- Production deployments should replace the development JWT secret and database password.

## 13. Error behavior

API exceptions return:

```json
{"error":"Error description"}
```

Validation failures return 400. Missing/unauthorized resources generally return 404 or 401/403 according to Spring Security and controller logic.

## 14. Testing

The existing test suite contains `JwtServiceTest`, which verifies JWT creation, email extraction, and role extraction.

Run tests with:

```powershell
mvn test
```

Additional tests are recommended for:

- Registration and login
- Refresh-token revocation
- Owner isolation
- PDF/DOCX/text extraction
- Chunk overlap
- Embedding dimension validation
- pgvector retrieval
- Gemini failure handling
- Streaming behavior
- Conversation and memory CRUD

## 15. Current implementation limitations

- Streaming sends one full response inside an SSE envelope; it does not incrementally stream Gemini tokens.
- `/chat/stop` does not cancel a request.
- Regeneration does not inspect or remove prior assistant context.
- Forgot/reset-password are placeholders.
- Settings PUT requests are not persisted.
- Feedback is process-memory-only.
- Analytics token/performance values are placeholders.
- The conversation summary table has no active summarization service.
- Redis, RAG result caching, and Bucket4j rate limiting are not yet integrated.
- Gemini failure is exposed mainly through `IllegalStateException` handling and may need HTTP-specific mapping in a future refinement.
