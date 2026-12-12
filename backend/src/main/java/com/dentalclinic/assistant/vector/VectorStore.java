package com.dentalclinic.assistant.vector;

import java.util.Collection;
import java.util.List;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import com.dentalclinic.assistant.config.GeminiProperties;
import com.dentalclinic.assistant.config.VectorProperties;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;

// Kho vector trên PostgreSQL + pgvector, thay cho Qdrant. Kết nối riêng (không phải bean DataSource)
// để không ảnh hưởng CSDL MySQL của nghiệp vụ; PostgreSQL tắt thì chỉ trợ lý báo lỗi, phần còn lại vẫn chạy.
@Slf4j
@Component
public class VectorStore {
    // Một đoạn tài liệu kèm vector
    public record Chunk(int documentId, String documentName, String documentType, String location, String content,
            float[] embedding) {
    }

    // Một kết quả tìm kiếm; score là độ tương đồng cosine (càng gần 1 càng giống)
    public record Hit(int documentId, String documentName, String documentType, String location, String content,
            double score) {
    }

    private final HikariDataSource dataSource;
    private final JdbcTemplate jdbc;
    private final int dimensions;
    private volatile boolean ready;

    public VectorStore(VectorProperties properties, GeminiProperties geminiProperties) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(properties.getUrl());
        config.setUsername(properties.getUsername());
        config.setPassword(properties.getPassword());
        config.setMaximumPoolSize(4);
        config.setPoolName("vector-store");
        // Không chặn khởi động backend khi PostgreSQL chưa bật
        config.setInitializationFailTimeout(-1);
        config.setConnectionTimeout(5000);
        this.dataSource = new HikariDataSource(config);
        this.jdbc = new JdbcTemplate(dataSource);
        this.dimensions = geminiProperties.getEmbeddingDimensions();
    }

    @PreDestroy
    void close() {
        dataSource.close();
    }

    // Tạo extension, bảng và chỉ mục lần đầu dùng
    private void ensureSchema() {
        if (ready) {
            return;
        }
        synchronized (this) {
            if (ready) {
                return;
            }
            try {
                jdbc.execute("CREATE EXTENSION IF NOT EXISTS vector");
                jdbc.execute("""
                        CREATE TABLE IF NOT EXISTS doan_tai_lieu (
                            id BIGSERIAL PRIMARY KEY,
                            ma_tai_lieu INT NOT NULL,
                            ten_tai_lieu VARCHAR(200) NOT NULL,
                            loai_tai_lieu VARCHAR(30) NOT NULL,
                            vi_tri VARCHAR(255),
                            noi_dung TEXT NOT NULL,
                            embedding vector(%d) NOT NULL
                        )""".formatted(dimensions));
                jdbc.execute("CREATE INDEX IF NOT EXISTS ix_doan_tai_lieu_tai_lieu ON doan_tai_lieu (ma_tai_lieu)");
                jdbc.execute("CREATE INDEX IF NOT EXISTS ix_doan_tai_lieu_vector ON doan_tai_lieu "
                        + "USING hnsw (embedding vector_cosine_ops)");
                ready = true;
            } catch (DataAccessException e) {
                throw unavailable(e);
            }
        }
    }

    public void addAll(List<Chunk> chunks) {
        ensureSchema();
        try {
            jdbc.batchUpdate("""
                    INSERT INTO doan_tai_lieu (ma_tai_lieu, ten_tai_lieu, loai_tai_lieu, vi_tri, noi_dung, embedding)
                    VALUES (?, ?, ?, ?, ?, ?::vector)""", chunks, chunks.size(), (ps, c) -> {
                ps.setInt(1, c.documentId());
                ps.setString(2, c.documentName());
                ps.setString(3, c.documentType());
                ps.setString(4, c.location());
                ps.setString(5, c.content());
                ps.setString(6, literal(c.embedding()));
            });
        } catch (DataAccessException e) {
            throw unavailable(e);
        }
    }

    public void deleteByDocument(int documentId) {
        ensureSchema();
        try {
            jdbc.update("DELETE FROM doan_tai_lieu WHERE ma_tai_lieu = ?", documentId);
        } catch (DataAccessException e) {
            throw unavailable(e);
        }
    }

    // BR-61: lọc loại tài liệu ngay trong câu tìm kiếm, không gửi đoạn ngoài quyền cho Gemini
    public List<Hit> search(float[] query, Collection<String> allowedTypes, int topK) {
        ensureSchema();
        if (allowedTypes.isEmpty()) {
            return List.of();
        }
        String vector = literal(query);
        try {
            return jdbc.query(con -> {
                var ps = con.prepareStatement("""
                        SELECT ma_tai_lieu, ten_tai_lieu, loai_tai_lieu, vi_tri, noi_dung,
                               1 - (embedding <=> ?::vector) AS score
                        FROM doan_tai_lieu
                        WHERE loai_tai_lieu = ANY (?)
                        ORDER BY embedding <=> ?::vector
                        LIMIT ?""");
                ps.setString(1, vector);
                ps.setArray(2, con.createArrayOf("varchar", allowedTypes.toArray()));
                ps.setString(3, vector);
                ps.setInt(4, topK);
                return ps;
            }, (rs, i) -> new Hit(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                    rs.getDouble(6)));
        } catch (DataAccessException e) {
            throw unavailable(e);
        }
    }

    // Số đoạn đã nạp của từng tài liệu: [ma_tai_lieu, số đoạn]
    public java.util.Map<Integer, Integer> countByDocument() {
        ensureSchema();
        try {
            java.util.Map<Integer, Integer> counts = new java.util.HashMap<>();
            jdbc.query("SELECT ma_tai_lieu, COUNT(*) FROM doan_tai_lieu GROUP BY ma_tai_lieu",
                    rs -> {
                        counts.put(rs.getInt(1), rs.getInt(2));
                    });
            return counts;
        } catch (DataAccessException e) {
            throw unavailable(e);
        }
    }

    private static String literal(float[] vector) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(vector[i]);
        }
        return sb.append(']').toString();
    }

    private static AppException unavailable(DataAccessException e) {
        log.warn("Kho vector PostgreSQL lỗi: {}", e.getMostSpecificCause().getMessage());
        return new AppException(ResponseCode.AI_UNAVAILABLE, "Kho tài liệu của trợ lý chưa sẵn sàng");
    }
}
