package com.memoryai.conversation;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {
    Page<Conversation> findByUserIdAndDeletedFalseOrderByUpdatedAtDesc(UUID userId, Pageable p);

    Page<Conversation> findByUserIdAndDeletedFalseAndTitleContainingIgnoreCase(UUID userId, String title, Pageable p);

    Optional<Conversation> findByIdAndUserIdAndDeletedFalse(UUID id, UUID userId);

    Optional<Conversation> findByIdAndUserId(UUID id, UUID userId);
}
