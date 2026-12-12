package com.dentalclinic.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import com.dentalclinic.assistant.vector.VectorStore;

class AssistantServiceTest {
    private static VectorStore.Hit hit(int documentId, double score) {
        return new VectorStore.Hit(documentId, "TL" + documentId, "quy_trinh", "Mục", "nội dung", score);
    }

    @Test
    void diversifyKeepsAtMostTwoPiecesPerDocumentAndTopK() {
        List<VectorStore.Hit> candidates = List.of(hit(1, 0.80), hit(1, 0.79), hit(1, 0.78), hit(1, 0.77),
                hit(2, 0.76), hit(3, 0.75), hit(2, 0.74), hit(2, 0.73), hit(4, 0.72), hit(5, 0.71));

        List<VectorStore.Hit> result = AssistantService.diversify(candidates, 2, 6);

        assertThat(result).extracting(VectorStore.Hit::documentId).containsExactly(1, 1, 2, 3, 2, 4);
        assertThat(result.get(0).score()).isEqualTo(0.80);
    }

    @Test
    void numberCitationsRenumbersByFirstAppearanceAndDropsUnknownNumbers() {
        List<VectorStore.Hit> hits = List.of(hit(1, 0.9), hit(2, 0.8), hit(3, 0.7));

        AssistantService.Cited cited = AssistantService.numberCitations("A [3]. B [1, 3]. C [9].", hits);

        assertThat(cited.text()).isEqualTo("A [1]. B [2][1]. C .");
        assertThat(cited.sources()).extracting(ConversationStore.Source::documentId).containsExactly(3, 1);
    }

    @Test
    void notFoundAnswerHasNoCitations() {
        AssistantService.Cited cited = AssistantService.extractCitations(
                "Không tìm thấy trong tài liệu nội bộ [1]", List.of(hit(1, 0.9)));

        assertThat(cited.text()).isEqualTo(AssistantService.NOT_FOUND);
        assertThat(cited.sources()).isEmpty();
    }
}
