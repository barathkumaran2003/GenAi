package com.memoryai.ai;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Comparator;

@Service
public class RagService {
    private final EmbeddingService embeddings;
    private final JdbcTemplate jdbc;

    public record Chunk(UUID id, String content, String fileName) {}

    public RagService(EmbeddingService embeddings, JdbcTemplate jdbc) {
        this.embeddings = embeddings;
        this.jdbc = jdbc;
    }

    public void ingest(UUID documentId, UUID userId, String fileName, String fileType, byte[] bytes) {
        String text = extractText(fileName, fileType, bytes);
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("The document has no extractable text");
        }

        List<String> chunks = chunkText(text, 1200, 150);
        for (int i = 0; i < chunks.size(); i++) {
            List<Float> vector = embeddings.embed(chunks.get(i));
            jdbc.update("INSERT INTO document_chunks "
                            + "(id, document_id, user_id, chunk_content, embedding, chunk_index, created_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                    UUID.randomUUID(), documentId, userId, chunks.get(i), vectorString(vector), i, Instant.now());
        }
    }

    public List<Chunk> search(UUID userId, String query, int limit) {
        List<Float> vector = embeddings.embed(query);
        record ScoredChunk(Chunk chunk, double score) {}

        List<ScoredChunk> scored = jdbc.query("SELECT dc.id, dc.chunk_content, dc.embedding, d.file_name "
                        + "FROM document_chunks dc JOIN documents d ON d.id = dc.document_id "
                        + "WHERE dc.user_id = ?",
                ps -> ps.setObject(1, userId),
                (rs, rowNum) -> new ScoredChunk(
                        new Chunk((UUID) rs.getObject("id"), rs.getString("chunk_content"), rs.getString("file_name")),
                        cosineSimilarity(vector, parseVector(rs.getString("embedding")))));

        return scored.stream()
                .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed())
                .limit(Math.max(limit, 0))
                .map(ScoredChunk::chunk)
                .toList();
    }

    public List<String> chunkText(String text, int targetSize, int overlap) {
        List<String> result = new ArrayList<>();
        String normalized = text.replace("\r", " ").replace("\n", " ").replaceAll("\\s+", " ").trim();
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(start + targetSize, normalized.length());
            if (end < normalized.length()) {
                int boundary = normalized.lastIndexOf(' ', end);
                if (boundary > start + targetSize / 2) end = boundary;
            }
            result.add(normalized.substring(start, end).trim());
            if (end >= normalized.length()) break;
            start = Math.max(end - overlap, start + 1);
        }
        return result;
    }

    private String extractText(String fileName, String fileType, byte[] bytes) {
        String lower = fileName == null ? "" : fileName.toLowerCase();
        try {
            if (lower.endsWith(".pdf") || "application/pdf".equals(fileType)) {
                try (PDDocument document = Loader.loadPDF(bytes)) {
                    return new PDFTextStripper().getText(document);
                }
            }
            if (lower.endsWith(".docx")
                    || "application/vnd.openxmlformats-officedocument.wordprocessingml.document".equals(fileType)) {
                try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes))) {
                    StringBuilder text = new StringBuilder();
                    for (XWPFParagraph paragraph : document.getParagraphs()) {
                        text.append(paragraph.getText()).append('\n');
                    }
                    return text.toString();
                }
            }
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Could not extract text from " + fileName + ": " + e.getMessage(), e);
        }
    }

    private static List<Float> parseVector(String value) {
        if (value == null || value.length() < 2) return List.of();
        String[] parts = value.substring(1, value.length() - 1).split(",");
        List<Float> vector = new ArrayList<>(parts.length);
        for (String part : parts) {
            vector.add(Float.parseFloat(part.trim()));
        }
        return vector;
    }

    private static double cosineSimilarity(List<Float> left, List<Float> right) {
        int size = Math.min(left.size(), right.size());
        if (size == 0) return Double.NEGATIVE_INFINITY;
        double dot = 0.0;
        double leftMagnitude = 0.0;
        double rightMagnitude = 0.0;
        for (int i = 0; i < size; i++) {
            double l = left.get(i);
            double r = right.get(i);
            dot += l * r;
            leftMagnitude += l * l;
            rightMagnitude += r * r;
        }
        if (leftMagnitude == 0.0 || rightMagnitude == 0.0) return Double.NEGATIVE_INFINITY;
        return dot / (Math.sqrt(leftMagnitude) * Math.sqrt(rightMagnitude));
    }

    private static String vectorString(List<Float> vector) {
        StringBuilder value = new StringBuilder("[");
        for (int i = 0; i < vector.size(); i++) {
            if (i > 0) value.append(',');
            value.append(vector.get(i));
        }
        return value.append(']').toString();
    }
}
