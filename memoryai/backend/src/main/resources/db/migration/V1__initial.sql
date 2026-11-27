CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE users (
 id UUID PRIMARY KEY, name VARCHAR(120) NOT NULL, email VARCHAR(255) UNIQUE NOT NULL,
 password_hash VARCHAR(255) NOT NULL, role VARCHAR(20) NOT NULL, status VARCHAR(20) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE refresh_tokens (
 id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 token_hash VARCHAR(255) NOT NULL, expires_at TIMESTAMPTZ NOT NULL,
 revoked_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE conversations (
 id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 title VARCHAR(200) NOT NULL, summary TEXT, status VARCHAR(20) NOT NULL,
 is_pinned BOOLEAN NOT NULL DEFAULT FALSE, is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL, last_message_at TIMESTAMPTZ
);
CREATE INDEX idx_conversations_user ON conversations(user_id, updated_at DESC);
CREATE TABLE messages (
 id UUID PRIMARY KEY, conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
 user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, role VARCHAR(20) NOT NULL,
 content TEXT NOT NULL, token_count INTEGER, model_name VARCHAR(100),
 response_time_ms BIGINT, created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_messages_conversation ON messages(conversation_id, created_at);
CREATE TABLE user_memories (
 id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 memory_key VARCHAR(200) NOT NULL, memory_value TEXT NOT NULL, memory_type VARCHAR(50) NOT NULL,
 embedding vector(768), importance_score REAL NOT NULL DEFAULT 0.5,
 confidence_score REAL NOT NULL DEFAULT 0.5, source_conversation_id UUID,
 is_pinned BOOLEAN NOT NULL DEFAULT FALSE, is_active BOOLEAN NOT NULL DEFAULT TRUE,
 is_deleted BOOLEAN NOT NULL DEFAULT FALSE, last_accessed_at TIMESTAMPTZ,
 created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL
);
