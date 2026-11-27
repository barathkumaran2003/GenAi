package com.memoryai.chat;

import com.memoryai.ai.GeminiService;
import com.memoryai.ai.RagService;
import com.memoryai.common.ApiException;
import com.memoryai.conversation.*;
import com.memoryai.memory.*;
import com.memoryai.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {
    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final UserMemoryRepository memories;
    private final GeminiService gemini;
    private final RagService rag;
    private final UserRepository users;

    public ChatController(ConversationRepository c, MessageRepository m, UserMemoryRepository mem,
                          GeminiService g, RagService rag, UserRepository u) {
        conversations = c;
        messages = m;
        memories = mem;
        gemini = g;
        this.rag = rag;
        users = u;
    }

    public record ChatRequest(UUID conversationId, @NotBlank String message, Boolean stream, List<UUID> attachments) {
    }

    public record Usage(int inputTokens, int outputTokens) {
    }

    public record ChatResponse(UUID conversationId, UUID messageId, String role, String content, boolean memoryUsed,
                               List<String> sources, Usage usage, Instant createdAt) {
    }

    @PostMapping("/send")
    public ChatResponse send(@Valid @RequestBody ChatRequest r, Authentication a) {
        return respond(r, a);
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<StreamingResponseBody> stream(@Valid @RequestBody ChatRequest r, Authentication a) {
        ChatResponse response = respond(r, a);
        StreamingResponseBody body = out -> {
            try (OutputStreamWriter w = new OutputStreamWriter(out, StandardCharsets.UTF_8)) {
                w.write("data: " + response.content().replace("\n", "\\n") + "\n\n");
                w.flush();
            }
        };
        return ResponseEntity.ok(body);
    }

    @PostMapping("/regenerate/{messageId}")
    public ChatResponse regenerate(@PathVariable UUID messageId, Authentication a) {
        UUID uid = user(a);
        Message old = messages.findByIdAndUserId(messageId, uid).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Message not found"));
        return respond(new ChatRequest(old.getConversationId(), "Please provide a new response to the previous user request.", true, List.of()), a);
    }

    @PutMapping("/messages/{messageId}")
    public void edit(@PathVariable UUID messageId, @RequestBody Map<String, String> r, Authentication a) {
        UUID uid = user(a);
        Message m = messages.findByIdAndUserId(messageId, uid).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Message not found"));
        m.setContent(r.get("content"));
        messages.save(m);
    }

    @DeleteMapping("/messages/{messageId}")
    public void deleteMessage(@PathVariable UUID messageId, Authentication a) {
        UUID uid = user(a);
        Message m = messages.findByIdAndUserId(messageId, uid).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Message not found"));
        messages.delete(m);
    }

    @PostMapping("/stop")
    public ResponseEntity<Void> stop() {
        return ResponseEntity.accepted().build();
    }

    private ChatResponse respond(ChatRequest r, Authentication a) {
        UUID uid = user(a);
        Conversation c;
        if (r.conversationId() != null)
            c = conversations.findByIdAndUserIdAndDeletedFalse(r.conversationId(), uid).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found"));
        else {
            c = new Conversation();
            c.setUserId(uid);
            c.setTitle(r.message().length() > 40 ? r.message().substring(0, 40) + "..." : r.message());
            c.setStatus("ACTIVE");
            c = conversations.save(c);
        }
        Message userMessage = new Message();
        userMessage.setConversationId(c.getId());
        userMessage.setUserId(uid);
        userMessage.setRole("user");
        userMessage.setContent(r.message());
        messages.save(userMessage);
        List<Message> history = new ArrayList<>(messages.findTop20ByConversationIdAndUserIdOrderByCreatedAtDesc(c.getId(), uid));
        Collections.reverse(history);
        StringBuilder context = new StringBuilder();
        if (c.getSummary() != null && !c.getSummary().isBlank())
            context.append("Conversation summary: ").append(c.getSummary()).append("\n");
        List<UserMemory> ms = memories.findByUserIdAndDeletedFalseAndActiveTrue(uid);
        boolean memoryUsed = !ms.isEmpty();
        if (memoryUsed) {
            context.append("Relevant user memories:\n");
            ms.stream().limit(8).forEach(m -> context.append("- ").append(m.getMemoryValue()).append("\n"));
        }
        List<String> sources = new ArrayList<>();
        try {
            List<RagService.Chunk> chunks = rag.search(uid, r.message(), 8);
            if (!chunks.isEmpty()) {
                context.append("Relevant document context:\n");
                for (RagService.Chunk chunk : chunks) {
                    context.append("[Source: ").append(chunk.fileName()).append("] ")
                            .append(chunk.content()).append("\n");
                    if (!sources.contains(chunk.fileName())) sources.add(chunk.fileName());
                }
            }
        } catch (IllegalStateException ignored) {
            // Chat remains available when embeddings or Gemini configuration is missing.
        }
        for (Message m : history) {
            context.append(m.getRole()).append(": ").append(m.getContent()).append("\n");
        }
        long begun = System.currentTimeMillis();
        String answer = gemini.generate("You are MemoryAI, a helpful, accurate, context-aware conversational assistant.", context.toString(), r.message());
        long latency = System.currentTimeMillis() - begun;
        Message assistant = new Message();
        assistant.setConversationId(c.getId());
        assistant.setUserId(uid);
        assistant.setRole("assistant");
        assistant.setContent(answer);
        assistant.setModelName("gemini");
        assistant.setResponseTimeMs(latency);
        assistant = messages.save(assistant);
        c.setLastMessageAt(Instant.now());
        c.setUpdatedAt(Instant.now());
        conversations.save(c);
        return new ChatResponse(c.getId(), assistant.getId(), "assistant", answer, memoryUsed, sources, new Usage(r.message().length() / 4, answer.length() / 4), assistant.getCreatedAt());
    }

    private UUID user(Authentication a) {
        return users.findByEmailIgnoreCase(a.getName()).orElseThrow().getId();
    }
}
