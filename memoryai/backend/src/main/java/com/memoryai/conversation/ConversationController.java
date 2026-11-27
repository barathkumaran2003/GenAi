package com.memoryai.conversation;

import com.memoryai.common.ApiException;
import com.memoryai.user.UserRepository;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationController {
    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final UserRepository users;

    public ConversationController(ConversationRepository conversations, MessageRepository messages, UserRepository users) {
        this.conversations = conversations;
        this.messages = messages;
        this.users = users;
    }

    record ConversationRequest(String title) {
    }

    record ConversationDto(UUID id, String title, String summary, boolean pinned, String status, Instant updatedAt,
                           Instant lastMessageAt) {
    }

    record MessageDto(UUID id, String role, String content, Instant createdAt) {
    }

    @PostMapping
    public ConversationDto create(@RequestBody ConversationRequest r, Authentication a) {
        UUID uid = user(a);
        Conversation c = new Conversation();
        c.setUserId(uid);
        c.setTitle(r.title() == null || r.title().isBlank() ? "New conversation" : r.title().trim());
        c.setStatus("ACTIVE");
        c = conversations.save(c);
        return dto(c);
    }

    @GetMapping
    public Page<ConversationDto> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size, Authentication a) {
        return conversations.findByUserIdAndDeletedFalseOrderByUpdatedAtDesc(user(a), PageRequest.of(page, size)).map(this::dto);
    }

    @GetMapping("/search")
    public Page<ConversationDto> search(@RequestParam String q, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size, Authentication a) {
        return conversations.findByUserIdAndDeletedFalseAndTitleContainingIgnoreCase(user(a), q, PageRequest.of(page, size)).map(this::dto);
    }

    @GetMapping("/{id}")
    public ConversationDto get(@PathVariable UUID id, Authentication a) {
        return dto(conversations.findByIdAndUserIdAndDeletedFalse(id, user(a)).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found")));
    }

    @PutMapping("/{id}")
    public ConversationDto update(@PathVariable UUID id, @RequestBody ConversationRequest r, Authentication a) {
        Conversation c = conversations.findByIdAndUserIdAndDeletedFalse(id, user(a)).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found"));
        if (r.title() != null && !r.title().isBlank()) c.setTitle(r.title().trim());
        c.setUpdatedAt(Instant.now());
        return dto(conversations.save(c));
    }

    @PostMapping("/{id}/archive")
    public ConversationDto archive(@PathVariable UUID id, Authentication a) {
        Conversation c = getEntity(id, a);
        c.setStatus("ARCHIVED");
        return dto(conversations.save(c));
    }

    @PostMapping("/{id}/restore")
    public ConversationDto restore(@PathVariable UUID id, Authentication a) {
        Conversation c = conversations.findByIdAndUserId(id, user(a)).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found"));
        c.setDeleted(false);
        c.setStatus("ACTIVE");
        return dto(conversations.save(c));
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id, Authentication a) {
        Conversation c = getEntity(id, a);
        c.setDeleted(true);
        conversations.save(c);
    }

    @GetMapping("/{id}/messages")
    public Page<MessageDto> messageHistory(@PathVariable UUID id, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size, Authentication a) {
        UUID uid = user(a);
        conversations.findByIdAndUserIdAndDeletedFalse(id, uid).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found"));
        return messages.findByConversationIdAndUserIdOrderByCreatedAtAsc(id, uid, PageRequest.of(page, size)).map(m -> new MessageDto(m.getId(), m.getRole(), m.getContent(), m.getCreatedAt()));
    }

    private Conversation getEntity(UUID id, Authentication a) {
        return conversations.findByIdAndUserIdAndDeletedFalse(id, user(a)).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found"));
    }

    private UUID user(Authentication a) {
        return users.findByEmailIgnoreCase(a.getName()).orElseThrow().getId();
    }

    private ConversationDto dto(Conversation c) {
        return new ConversationDto(c.getId(), c.getTitle(), c.getSummary(), c.isPinned(), c.getStatus(), c.getUpdatedAt(), c.getLastMessageAt());
    }
}
