package com.memoryai.document;

import com.memoryai.ai.RagService;
import com.memoryai.common.ApiException;
import com.memoryai.user.UserRepository;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.*;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {
    private final DocumentRepository repo;
    private final UserRepository users;
    private final RagService rag;

    public DocumentController(DocumentRepository repo, UserRepository users, RagService rag) {
        this.repo = repo;
        this.users = users;
        this.rag = rag;
    }

    public record Dto(UUID id, String fileName, String fileType, String status, Instant createdAt) {
    }

    @PostMapping("/upload")
    public Dto upload(@RequestParam("file") MultipartFile file, Authentication a) throws Exception {
        if (file.isEmpty() || file.getSize() > 20 * 1024 * 1024)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid or oversized file");
        String name = Path.of(file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename()).getFileName().toString();
        if (!name.toLowerCase().matches(".*\\.(pdf|docx|txt|md)$"))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported file type");
        UUID uid = user(a);
        Path dir = Files.createDirectories(Path.of("uploads", uid.toString()));
        String safe = UUID.randomUUID() + "-" + name;
        Path stored = dir.resolve(safe);
        Files.copy(file.getInputStream(), stored, StandardCopyOption.REPLACE_EXISTING);
        DocumentEntity d = new DocumentEntity();
        d.setUserId(uid);
        d.setFileName(name);
        d.setFileType(file.getContentType());
        d.setStoragePath(stored.toString());
        try {
            d.setStatus("PROCESSING");
            d = repo.save(d);
            rag.ingest(d.getId(), uid, name, file.getContentType(), Files.readAllBytes(stored));
            d.setStatus("PROCESSED");
            d = repo.save(d);
        } catch (IllegalArgumentException e) {
            d.setStatus("FAILED");
            repo.save(d);
            throw new ApiException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            d.setStatus("FAILED");
            repo.save(d);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
        }
        return dto(d);
    }

    @GetMapping
    public Page<Dto> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size, Authentication a) {
        return repo.findByUserId(user(a), PageRequest.of(page, size)).map(this::dto);
    }

    @GetMapping("/{id}")
    public Dto get(@PathVariable UUID id, Authentication a) {
        return dto(entity(id, a));
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id, Authentication a) {
        DocumentEntity d = entity(id, a);
        try {
            Files.deleteIfExists(Path.of(d.getStoragePath()));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        repo.delete(d);
    }

    @PostMapping("/search")
    public List<Dto> search(@RequestParam String q, Authentication a) {
        return repo.findByUserId(user(a), PageRequest.of(0, 20)).stream().filter(d -> d.getFileName().toLowerCase().contains(q.toLowerCase())).map(this::dto).toList();
    }

    private DocumentEntity entity(UUID id, Authentication a) {
        return repo.findByIdAndUserId(id, user(a)).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found"));
    }

    private UUID user(Authentication a) {
        return users.findByEmailIgnoreCase(a.getName()).orElseThrow().getId();
    }

    private Dto dto(DocumentEntity d) {
        return new Dto(d.getId(), d.getFileName(), d.getFileType(), d.getStatus(), d.getCreatedAt());
    }
}
