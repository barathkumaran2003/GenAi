CREATE TABLE conversation_summaries (
 id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
 summary TEXT NOT NULL, message_range_start INTEGER NOT NULL, message_range_end INTEGER NOT NULL,
 created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE documents (
 id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 file_name VARCHAR(255) NOT NULL, file_type VARCHAR(100) NOT NULL,
 storage_path VARCHAR(500) NOT NULL, status VARCHAR(20) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE document_chunks (
 id UUID PRIMARY KEY, document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
 user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 chunk_content TEXT NOT NULL, embedding vector(768), chunk_index INTEGER NOT NULL,
 created_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE user_settings (
 id UUID PRIMARY KEY, user_id UUID UNIQUE NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 memory_enabled BOOLEAN NOT NULL DEFAULT TRUE, personalization_enabled BOOLEAN NOT NULL DEFAULT TRUE,
 preferred_language VARCHAR(20) NOT NULL DEFAULT 'en', response_style VARCHAR(20) NOT NULL DEFAULT 'balanced',
 theme VARCHAR(20) NOT NULL DEFAULT 'dark', created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE feedback (
 id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 message_id UUID NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
 rating INTEGER NOT NULL, comment TEXT, created_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE usage_logs (
 id UUID PRIMARY KEY, user_id UUID REFERENCES users(id) ON DELETE CASCADE,
 model_name VARCHAR(100), input_tokens INTEGER, output_tokens INTEGER,
 latency_ms BIGINT, status VARCHAR(20) NOT NULL, created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_user_memories_user ON user_memories(user_id, updated_at DESC);
CREATE INDEX idx_document_chunks_document ON document_chunks(document_id, chunk_index);
CREATE INDEX idx_documents_user ON documents(user_id, created_at DESC);
CREATE INDEX idx_usage_logs_user ON usage_logs(user_id, created_at DESC);
