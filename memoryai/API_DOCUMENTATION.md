# MemoryAI API

The REST API uses bearer JWT authentication except for `/api/v1/auth/**`, health, and OpenAPI endpoints.

## Authentication

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`
- `POST /api/v1/auth/forgot-password`
- `POST /api/v1/auth/reset-password`
- `GET /api/v1/auth/me`

Refresh tokens are random values stored only as SHA-256 hashes and are rotated/revoked on refresh.

## Chat and conversations

- `POST /api/v1/chat/send`
- `POST /api/v1/chat/stream`
- `POST /api/v1/chat/regenerate/{messageId}`
- `PUT /api/v1/chat/messages/{messageId}`
- `DELETE /api/v1/chat/messages/{messageId}`
- `POST /api/v1/chat/stop`
- `POST/GET/PUT/DELETE /api/v1/conversations`
- `GET /api/v1/conversations/{id}/messages`

## Memory and documents

- `GET/POST /api/v1/memory`
- `PUT/DELETE /api/v1/memory/{id}`
- `POST /api/v1/memory/search`
- `POST /api/v1/memory/{id}/pin`
- `POST /api/v1/documents/upload`
- `GET/DELETE /api/v1/documents/{id}`

Responses use JSON; chat streaming uses `text/event-stream`.
