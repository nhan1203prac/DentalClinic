package com.dentalclinic.assistant.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.assistant.entity.Citation;

public interface CitationRepository extends JpaRepository<Citation, Integer> {
    boolean existsByDocument_DocumentId(Integer documentId);

    // Thứ tự mã trích dẫn trùng với số [n] trong câu trả lời
    @EntityGraph(attributePaths = "document")
    List<Citation> findByMessage_MessageIdInOrderByCitationIdAsc(Collection<Integer> messageIds);
}
