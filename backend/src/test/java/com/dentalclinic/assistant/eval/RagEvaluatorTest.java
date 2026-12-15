package com.dentalclinic.assistant.eval;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class RagEvaluatorTest {

    @Test
    void parsesQuotedCellsWithCommasQuotesAndNewlines() {
        List<List<String>> rows = RagEvaluator.parseCsv("id,cau_hoi\r\n1,\"Giá, \"\"niềng\"\"\nbao nhiêu?\"\r\n2,x");

        assertEquals(3, rows.size());
        assertEquals(List.of("1", "Giá, \"niềng\"\nbao nhiêu?"), rows.get(1));
        assertEquals(List.of("2", "x"), rows.get(2));
    }

    @Test
    void matchesDocumentNamesIgnoringCaseAccentsAndExtraWords() {
        assertTrue(RagEvaluator.matchesSource("Bảng giá dịch vụ", "Bang gia dich vu"));
        assertTrue(RagEvaluator.matchesSource("Chinh_sach_bao_hanh.docx", "Chinh sach bao hanh"));
        assertTrue(RagEvaluator.matchesSource("Phác đồ điều trị", "Bang gia dich vu|Phac do dieu tri"));
        assertFalse(RagEvaluator.matchesSource("Bảng giá dịch vụ", "Chinh sach bao hanh"));
        assertFalse(RagEvaluator.matchesSource("Bảng giá dịch vụ", ""));
    }
}
