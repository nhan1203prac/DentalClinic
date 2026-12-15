package com.dentalclinic.assistant.ingest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Component;

// Chia đoạn theo cấu trúc tiêu đề (requirements 4.2):
// (1) không gộp qua ranh giới Heading 1; (2) trong một Heading 1 mỗi Heading 2 (I. Đại cương, IV. Chỉ định...) mở một đoạn mới,
// trừ khi đoạn đang gom chưa đủ 80 từ thì gom tiếp mục kế (tối đa khoảng 400 từ); mục dài hơn 600 từ cắt theo
// đoạn văn, chồng lấn khoảng 50 từ; (3) đoạn cuối dưới 80 từ gộp vào đoạn trước
// cùng Heading 1; (4) các Heading 1 ngắn dưới 80 từ liền nhau gom chung tới khoảng 200 từ (tài liệu không có
// Heading 2 thì Heading 1 ngắn đứng lẻ gộp vào đoạn trước);
// (5) đầu mỗi đoạn ghi tên tài liệu và tên Heading 1 để vector biết đoạn thuộc bệnh hoặc chủ đề nào
@Component
public class Chunker {
    static final int TARGET_WORDS = 400;
    // Gom thêm mục con mà vượt số này thì cắt trước
    static final int MERGE_LIMIT_WORDS = 500;
    static final int MAX_SECTION_WORDS = 600;
    static final int WINDOW_WORDS = 450;
    static final int OVERLAP_WORDS = 50;
    static final int MIN_WORDS = 80;
    static final int SHORT_RUN_WORDS = 200;
    // TRICH_DAN.vi_tri tối đa 100 ký tự
    static final int MAX_LOCATION = 100;

    // Một đoạn đã chia: vị trí để trích dẫn và nội dung (đã có dòng đầu tên tài liệu – Heading 1)
    public record Piece(String location, String text) {
    }

    // Đoạn đang gom: các Heading 1 và vị trí mục con có trong đoạn, phần chữ và số từ
    private static final class Draft {
        final Set<String> topics = new LinkedHashSet<>();
        final List<String> labels = new ArrayList<>();
        final StringBuilder body = new StringBuilder();
        // Heading 2 của mục cuối đã thêm, để biết khi nào sang mục mới
        String lastGroup = "";
        int words;

        boolean isEmpty() {
            return words == 0;
        }

        void add(String topic, String label, String text, int count) {
            if (!topic.isEmpty()) {
                topics.add(topic);
            }
            if (!labels.contains(label)) {
                labels.add(label);
            }
            body.append(text.strip()).append("\n\n");
            words += count;
        }

        void absorb(Draft other) {
            topics.addAll(other.topics);
            other.labels.stream().filter(l -> !labels.contains(l)).forEach(labels::add);
            body.append(other.body);
            words += other.words;
        }
    }

    public List<Piece> chunk(String documentTitle, List<TextExtractor.Section> sections) {
        // (4) tài liệu chỉ có một cấp tiêu đề
        boolean flat = sections.stream().noneMatch(s -> s.path().size() >= 2);
        List<Draft> drafts = new ArrayList<>();
        Draft intro = null;
        Draft shortRun = null;
        int start = 0;
        while (start < sections.size()) {
            // (1) mỗi nhóm là các mục liền nhau cùng Heading 1
            String topic = topicOf(sections.get(start));
            int end = start;
            while (end < sections.size() && topicOf(sections.get(end)).equals(topic)) {
                end++;
            }
            List<Draft> group = chunkTopic(topic, sections.subList(start, end));
            // Phần mở đầu ngắn (trước Heading 1 đầu tiên) ghép vào đầu đoạn kế tiếp thay vì đứng riêng
            if (start == 0 && topic.isEmpty() && end < sections.size() && group.size() == 1
                    && group.get(0).words < MIN_WORDS) {
                intro = group.get(0);
                intro.labels.clear();
                start = end;
                continue;
            }
            if (intro != null) {
                intro.absorb(group.get(0));
                group.set(0, intro);
                intro = null;
            }
            // (4) Heading 1 ngắn dưới 80 từ liền nhau gom chung tới khoảng 200 từ: đoạn quá ngắn thì dòng đầu
            // chiếm gần hết nội dung, vector giống mọi câu hỏi và chen lên đầu kết quả tìm kiếm
            if (group.size() == 1 && group.get(0).words < MIN_WORDS) {
                if (shortRun != null && shortRun.words + group.get(0).words > SHORT_RUN_WORDS) {
                    addShortRun(drafts, shortRun, flat);
                    shortRun = null;
                }
                if (shortRun == null) {
                    shortRun = group.get(0);
                } else {
                    shortRun.absorb(group.get(0));
                }
            } else {
                if (shortRun != null) {
                    addShortRun(drafts, shortRun, flat);
                    shortRun = null;
                }
                drafts.addAll(group);
            }
            start = end;
        }
        if (shortRun != null) {
            addShortRun(drafts, shortRun, flat);
        }
        return drafts.stream().map(d -> toPiece(documentTitle, d)).toList();
    }

    // Tài liệu không có Heading 2: một Heading 1 ngắn đứng lẻ thì gộp vào đoạn trước thay vì đứng riêng
    private static void addShortRun(List<Draft> drafts, Draft shortRun, boolean flat) {
        if (flat && shortRun.topics.size() <= 1 && !drafts.isEmpty()) {
            drafts.get(drafts.size() - 1).absorb(shortRun);
        } else {
            drafts.add(shortRun);
        }
    }

    private List<Draft> chunkTopic(String topic, List<TextExtractor.Section> sections) {
        List<Draft> drafts = new ArrayList<>();
        Draft current = new Draft();
        for (TextExtractor.Section section : sections) {
            String label = labelOf(section);
            String heading = subHeadingOf(section);
            String text = heading.isEmpty() ? section.text() : heading + "\n" + section.text();
            int count = countWords(section.text());
            if (count > MAX_SECTION_WORDS) {
                current = flush(drafts, current);
                drafts.addAll(splitLong(topic, label, heading, section.text()));
                continue;
            }
            // (2) sang Heading 2 mới thì mở đoạn mới nếu đoạn đang gom đủ dài; mục ngắn thì gom, tối đa khoảng 400 từ.
            // Tách theo mục để câu hỏi về một mục (vd chống chỉ định) không bị loãng bởi các mục khác của cùng bài
            String group = groupOf(section);
            boolean newGroup = !group.equals(current.lastGroup);
            if (!current.isEmpty() && (current.words + count > MERGE_LIMIT_WORDS
                    || (newGroup && current.words >= MIN_WORDS))) {
                current = flush(drafts, current);
            }
            current.add(topic, label, text, count);
            current.lastGroup = group;
            if (current.words >= TARGET_WORDS) {
                current = flush(drafts, current);
            }
        }
        flush(drafts, current);
        // (3) đoạn cuối quá ngắn gộp vào đoạn trước cùng Heading 1
        if (drafts.size() >= 2 && drafts.get(drafts.size() - 1).words < MIN_WORDS) {
            Draft last = drafts.remove(drafts.size() - 1);
            drafts.get(drafts.size() - 1).absorb(last);
        }
        return drafts;
    }

    // Mục dài: cắt theo đoạn văn (dòng), mỗi phần khoảng 450 từ, phần sau mở đầu bằng 50 từ cuối của phần trước
    private List<Draft> splitLong(String topic, String label, String heading, String text) {
        List<String> paragraphs = new ArrayList<>();
        for (String paragraph : text.split("\n")) {
            if (paragraph.isBlank()) {
                continue;
            }
            String[] words = paragraph.strip().split("\\s+");
            // đoạn văn một mình đã quá dài thì cắt theo số từ
            for (int i = 0; i < words.length; i += WINDOW_WORDS) {
                paragraphs.add(String.join(" ", Arrays.copyOfRange(words, i, Math.min(words.length, i + WINDOW_WORDS))));
            }
        }
        List<Draft> drafts = new ArrayList<>();
        StringBuilder window = new StringBuilder();
        int words = 0;
        String overlap = "";
        for (String paragraph : paragraphs) {
            int count = countWords(paragraph);
            if (words > 0 && words + count > WINDOW_WORDS) {
                drafts.add(window(topic, label, heading, overlap, window.toString(), words));
                overlap = lastWords(window.toString(), OVERLAP_WORDS);
                window.setLength(0);
                words = 0;
            }
            window.append(paragraph).append('\n');
            words += count;
        }
        if (words > 0) {
            drafts.add(window(topic, label, heading, overlap, window.toString(), words));
        }
        return drafts;
    }

    private static Draft window(String topic, String label, String heading, String overlap, String text, int words) {
        Draft draft = new Draft();
        String body = (overlap.isEmpty() ? "" : "… " + overlap + "\n") + text;
        draft.add(topic, label, heading.isEmpty() ? body : heading + "\n" + body, words);
        return draft;
    }

    private static Draft flush(List<Draft> drafts, Draft current) {
        if (!current.isEmpty()) {
            drafts.add(current);
            return new Draft();
        }
        return current;
    }

    // (5) dòng đầu: tên tài liệu – Heading 1
    private static Piece toPiece(String documentTitle, Draft draft) {
        String header = draft.topics.isEmpty() ? documentTitle
                : documentTitle + " – " + String.join("; ", draft.topics);
        List<String> labels = draft.labels;
        String location = labels.size() == 1 ? labels.get(0) : labels.get(0) + " … " + labels.get(labels.size() - 1);
        return new Piece(shorten(location), header + "\n" + draft.body.toString().strip());
    }

    // PDF và phần trước Heading 1 đầu tiên không có Heading 1: coi là một nhóm chung
    private static String topicOf(TextExtractor.Section section) {
        return section.path().isEmpty() ? "" : section.path().get(0);
    }

    // Heading 2 của mục; tài liệu không có Heading 2 (PDF) coi là cùng một nhóm
    private static String groupOf(TextExtractor.Section section) {
        return section.path().size() < 2 ? "" : section.path().get(1);
    }

    // Tên các cấp tiêu đề dưới Heading 1 (Heading 2 – Heading 3...), ghi ở đầu phần chữ của mục
    private static String subHeadingOf(TextExtractor.Section section) {
        List<String> path = section.path();
        return path.size() <= 1 ? "" : String.join(" – ", path.subList(1, path.size()).stream()
                .filter(p -> !p.isBlank()).toList());
    }

    private static String labelOf(TextExtractor.Section section) {
        if (section.page() != null) {
            return "Trang " + section.page();
        }
        String label = String.join(" – ", section.path().stream().filter(Objects::nonNull)
                .filter(p -> !p.isBlank()).toList());
        return label.isEmpty() ? "Phần mở đầu" : label;
    }

    private static int countWords(String text) {
        String stripped = text.strip();
        return stripped.isEmpty() ? 0 : stripped.split("\\s+").length;
    }

    private static String lastWords(String text, int count) {
        String[] words = text.strip().split("\\s+");
        return String.join(" ", Arrays.copyOfRange(words, Math.max(0, words.length - count), words.length));
    }

    private static String shorten(String location) {
        return location.length() <= MAX_LOCATION ? location : location.substring(0, MAX_LOCATION - 1) + "…";
    }
}
