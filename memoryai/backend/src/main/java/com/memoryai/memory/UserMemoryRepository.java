package com.memoryai.memory;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface UserMemoryRepository extends JpaRepository<UserMemory,UUID>{
 Page<UserMemory> findByUserIdAndDeletedFalseOrderByUpdatedAtDesc(UUID userId,Pageable p);
 Page<UserMemory> findByUserIdAndDeletedFalseAndMemoryValueContainingIgnoreCase(UUID userId,String q,Pageable p);
 Optional<UserMemory> findByIdAndUserIdAndDeletedFalse(UUID id,UUID userId);
 List<UserMemory> findByUserIdAndDeletedFalseAndActiveTrue(UUID userId);
}
