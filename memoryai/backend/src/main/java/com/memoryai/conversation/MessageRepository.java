package com.memoryai.conversation;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface MessageRepository extends JpaRepository<Message,UUID>{
 Page<Message> findByConversationIdAndUserIdOrderByCreatedAtAsc(UUID conversationId,UUID userId,Pageable p);
 List<Message> findTop20ByConversationIdAndUserIdOrderByCreatedAtDesc(UUID conversationId,UUID userId);
 Optional<Message> findByIdAndUserId(UUID id,UUID userId);
}
