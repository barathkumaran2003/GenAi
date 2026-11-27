package com.memoryai.document;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface DocumentRepository extends JpaRepository<DocumentEntity,UUID>{
 Page<DocumentEntity> findByUserId(UUID userId,Pageable p); Optional<DocumentEntity> findByIdAndUserId(UUID id,UUID userId);
}
