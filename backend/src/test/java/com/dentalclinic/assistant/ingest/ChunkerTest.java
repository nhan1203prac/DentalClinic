package com.dentalclinic.assistant.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ChunkerTest {
    private final Chunker chunker = new Chunker();

    private static String words(String word, int count) {
        return IntStream.range(0, count).mapToObj(i -> word + i).collect(Collectors.joining(" "));
    }

    private static TextExtractor.Section section(String text, String... path) {
        return new TextExtractor.Section(List.of(path), text, null);
    }

    @Test
    void doesNotMergeAcrossHeading1() {
        List<Chunker.Piece> pieces = chunker.chunk("Phác đồ", List.of(
                section(words("a", 100), "Viêm tủy", "I. ĐỊNH NGHĨA"),
                section(words("b", 100), "Viêm lợi", "I. ĐỊNH NGHĨA")));

        assertThat(pieces).hasSize(2);
        assertThat(pieces.get(0).text()).startsWith("Phác đồ – Viêm tủy\n");
        assertThat(pieces.get(1).text()).startsWith("Phác đồ – Viêm lợi\n").doesNotContain("a0");
    }

    @Test
    void groupsHeading2UpToAbout400Words() {
        List<Chunker.Piece> pieces = chunker.chunk("Phác đồ", List.of(
                section(words("a", 150), "Viêm tủy", "I"),
                section(words("b", 150), "Viêm tủy", "II"),
                section(words("c", 150), "Viêm tủy", "III"),
                section(words("d", 150), "Viêm tủy", "IV")));

        // 150 + 150 = 300, thêm 150 vượt 400 -> đoạn mới
        assertThat(pieces).hasSize(2);
        assertThat(pieces.get(0).location()).isEqualTo("Viêm tủy – I … Viêm tủy – III");
        assertThat(pieces.get(1).text()).contains("IV\nd0");
    }

    @Test
    void splitsLongSectionByParagraphWithOverlap() {
        String text = IntStream.range(0, 8).mapToObj(i -> words("p" + i + "x", 100)).collect(Collectors.joining("\n"));
        List<Chunker.Piece> pieces = chunker.chunk("Kỹ thuật", List.of(section(text, "Nhổ răng", "V. CÁC BƯỚC")));

        assertThat(pieces).hasSize(2);
        assertThat(pieces.get(1).text()).startsWith("Kỹ thuật – Nhổ răng\nV. CÁC BƯỚC\n… p3x50");
    }

    @Test
    void mergesShortLastPieceIntoPrevious() {
        List<Chunker.Piece> pieces = chunker.chunk("Phác đồ", List.of(
                section(words("a", 420), "Viêm tủy", "I"),
                section(words("b", 50), "Viêm tủy", "II")));

        assertThat(pieces).hasSize(1);
        assertThat(pieces.get(0).text()).contains("b49");
    }

    @Test
    void flatDocumentMergesTooShortHeading1IntoPrevious() {
        List<Chunker.Piece> pieces = chunker.chunk("Bảng giá", List.of(
                section(words("a", 120), "Giá dịch vụ"),
                section(words("b", 100), "Ưu đãi"),
                section(words("c", 30), "Lưu ý")));

        assertThat(pieces).hasSize(2);
        assertThat(pieces.get(1).text()).startsWith("Bảng giá – Ưu đãi; Lưu ý\n");
    }

    @Test
    void mergesConsecutiveShortHeading1UpToAbout200Words() {
        List<Chunker.Piece> pieces = chunker.chunk("Chăm sóc", List.of(
                section(words("a", 120), "Sau nhổ răng", "Ngày đầu"),
                section(words("b", 45), "Sau trám răng"),
                section(words("c", 50), "Sau điều trị tủy"),
                section(words("d", 45), "Sau bọc sứ"),
                section(words("e", 70), "Sau tẩy trắng"),
                section(words("f", 60), "Khi niềng răng")));

        // 45 + 50 + 45 = 140, thêm 70 vượt 200 -> nhóm mới; Heading 1 dài vẫn đứng riêng
        assertThat(pieces).hasSize(3);
        assertThat(pieces.get(0).text()).startsWith("Chăm sóc – Sau nhổ răng\n");
        assertThat(pieces.get(1).text()).startsWith("Chăm sóc – Sau trám răng; Sau điều trị tủy; Sau bọc sứ\n");
        assertThat(pieces.get(2).text()).startsWith("Chăm sóc – Sau tẩy trắng; Khi niềng răng\n");
    }

    @Test
    void shortIntroIsMergedIntoFirstPiece() {
        List<Chunker.Piece> pieces = chunker.chunk("Bảo hành", List.of(
                section(words("intro", 30)),
                section(words("a", 200), "Thời hạn")));

        assertThat(pieces).hasSize(1);
        assertThat(pieces.get(0).text()).startsWith("Bảo hành – Thời hạn\nintro0").contains("a199");
        assertThat(pieces.get(0).location()).isEqualTo("Thời hạn");
    }
}
