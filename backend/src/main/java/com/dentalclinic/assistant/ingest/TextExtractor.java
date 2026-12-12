package com.dentalclinic.assistant.ingest;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFStyle;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Component;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;

// Đọc chữ từ DOCX (giữ cây tiêu đề mục để ghi vị trí trích dẫn) và PDF (theo trang)
@Component
public class TextExtractor {
    // Một mục của tài liệu: đường dẫn tiêu đề (Heading 1 trước), phần chữ, số trang (chỉ PDF)
    public record Section(List<String> path, String text, Integer page) {
    }

    // title: tiêu đề tài liệu (kiểu Title trong DOCX), null nếu không có
    public record Extracted(String title, List<Section> sections) {
    }

    private static final Pattern HEADING = Pattern.compile("(?i)^heading\\s*#?\\s*(\\d+)");

    public Extracted extract(String fileName, byte[] content) {
        String name = fileName.toLowerCase();
        String[] title = new String[1];
        List<Section> sections;
        try {
            if (name.endsWith(".docx")) {
                sections = fromDocx(content, title);
            } else if (name.endsWith(".pdf")) {
                sections = fromPdf(content);
            } else {
                throw new AppException(ResponseCode.INVALID_DOCUMENT, "Chỉ nhận file PDF hoặc DOCX");
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof AppException app) {
                throw app;
            }
            throw new AppException(ResponseCode.INVALID_DOCUMENT, "Không đọc được nội dung file");
        }
        List<Section> withText = sections.stream().filter(s -> !s.text().isBlank()).toList();
        if (withText.isEmpty()) {
            // thường là PDF dạng ảnh scan: hệ thống không nhận dạng chữ trong ảnh
            throw new AppException(ResponseCode.INVALID_DOCUMENT, "Không tìm thấy chữ trong tài liệu (có thể là file scan)");
        }
        return new Extracted(title[0], withText);
    }

    private List<Section> fromDocx(byte[] content, String[] title) throws IOException {
        List<Section> sections = new ArrayList<>();
        List<String> path = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(content))) {
            for (IBodyElement element : doc.getBodyElements()) {
                if (element instanceof XWPFParagraph paragraph) {
                    String line = paragraph.getText().trim();
                    if (line.isEmpty()) {
                        continue;
                    }
                    int level = headingLevel(doc, paragraph);
                    if (level >= 0) {
                        flush(sections, path, text);
                        // tiêu đề tài liệu (Title) không đưa vào đường dẫn mục
                        if (level == 0 && title[0] == null) {
                            title[0] = line;
                        }
                        if (level > 0) {
                            while (path.size() >= level) {
                                path.remove(path.size() - 1);
                            }
                            while (path.size() < level - 1) {
                                path.add("");
                            }
                            path.add(line);
                        }
                    } else {
                        text.append(isListItem(doc, paragraph) ? "- " : "").append(line).append('\n');
                    }
                } else if (element instanceof XWPFTable table) {
                    for (XWPFTableRow row : table.getRows()) {
                        List<String> cells = new ArrayList<>();
                        for (XWPFTableCell cell : row.getTableCells()) {
                            cells.add(cell.getText().trim().replaceAll("\\s+", " "));
                        }
                        text.append(String.join(" | ", cells)).append('\n');
                    }
                }
            }
        }
        flush(sections, path, text);
        return sections;
    }

    private List<Section> fromPdf(byte[] content) throws IOException {
        List<Section> sections = new ArrayList<>();
        try (PDDocument pdf = Loader.loadPDF(content)) {
            PDFTextStripper stripper = new PDFTextStripper();
            for (int page = 1; page <= pdf.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                sections.add(new Section(List.of(), stripper.getText(pdf).trim(), page));
            }
        }
        return sections;
    }

    private static void flush(List<Section> sections, List<String> path, StringBuilder text) {
        if (!text.isEmpty()) {
            sections.add(new Section(List.copyOf(path), text.toString().trim(), null));
            text.setLength(0);
        }
    }

    // -1: đoạn thường; 0: tiêu đề tài liệu; 1, 2...: cấp tiêu đề mục
    private static int headingLevel(XWPFDocument doc, XWPFParagraph paragraph) {
        String styleId = paragraph.getStyleID();
        if (styleId == null) {
            return -1;
        }
        XWPFStyle style = doc.getStyles() == null ? null : doc.getStyles().getStyle(styleId);
        String name = style != null && style.getName() != null ? style.getName() : styleId;
        if (name.equalsIgnoreCase("title")) {
            return 0;
        }
        Matcher matcher = HEADING.matcher(name);
        if (!matcher.find()) {
            matcher = HEADING.matcher(styleId);
            if (!matcher.find()) {
                return -1;
            }
        }
        return Math.max(1, Integer.parseInt(matcher.group(1)));
    }

    private static boolean isListItem(XWPFDocument doc, XWPFParagraph paragraph) {
        if (paragraph.getNumID() != null) {
            return true;
        }
        String styleId = paragraph.getStyleID();
        XWPFStyle style = styleId == null || doc.getStyles() == null ? null : doc.getStyles().getStyle(styleId);
        return style != null && style.getName() != null && style.getName().toLowerCase().contains("list");
    }
}
