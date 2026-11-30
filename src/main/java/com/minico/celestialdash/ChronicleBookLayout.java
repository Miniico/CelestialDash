package com.minico.celestialdash;

import java.util.ArrayList;
import java.util.List;

/** Conservative vanilla-font layout used only by the virtual reader. */
final class ChronicleBookLayout {
    static final int WIDTH = 108;
    static final int LINES_PER_PAGE = 12;

    private ChronicleBookLayout() {
    }

    static List<String> paginate(List<String> paragraphs) {
        List<Row> rows = new ArrayList<>();
        for (int paragraph = 0; paragraph < paragraphs.size(); paragraph++) {
            if (!rows.isEmpty()) {
                rows.add(new Row("", -1, 0, 0));
            }
            List<String> lines = wrap(paragraphs.get(paragraph));
            for (int line = 0; line < lines.size(); line++) {
                rows.add(new Row(lines.get(line), paragraph, line, lines.size()));
            }
        }
        List<String> pages = new ArrayList<>();
        for (int start = 0; start < rows.size();) {
            while (start < rows.size() && rows.get(start).text.isEmpty()) {
                start++;
            }
            if (start == rows.size()) {
                break;
            }
            int end = Math.min(start + LINES_PER_PAGE, rows.size());
            if (end < rows.size() && rows.get(end - 1).total == 1 && rows.get(end).paragraph == -1) {
                end--;
            }
            // Move a lone paragraph opening or closing line onto its companion page.
            if (end < rows.size() && rows.get(end - 1).paragraph == rows.get(end).paragraph
                    && rows.get(end).paragraph >= 0) {
                Row last = rows.get(end - 1);
                if (last.index == 0 || last.total - last.index - 1 == 1) {
                    end--;
                }
            }
            // Avoid a nearly empty final page, including with administrator-provided text.
            if (rows.size() - end > 0 && rows.size() - end < 4 && end - start > 6) {
                end = Math.max(start + 6, rows.size() - 4);
            }
            while (end > start && rows.get(end - 1).text.isEmpty()) {
                end--;
            }
            pages.add(String.join("\n", rows.subList(start, end).stream().map(Row::text).toList()));
            start = end;
        }
        return pages.isEmpty() ? List.of("") : List.copyOf(pages);
    }

    private static List<String> wrap(String paragraph) {
        List<String> lines = new ArrayList<>();
        String remaining = paragraph;
        boolean carriedBold = false;
        while (!remaining.isEmpty()) {
            int end = 0;
            int space = -1;
            int width = 0;
            boolean bold = carriedBold;
            boolean boldAtSpace = bold;
            while (end < remaining.length()) {
                int cp = remaining.codePointAt(end);
                if (cp == '§' && end + 1 < remaining.length()) {
                    char format = Character.toLowerCase(remaining.charAt(end + 1));
                    if (format == 'l') {
                        bold = true;
                    } else if ("0123456789abcdefr".indexOf(format) >= 0) {
                        bold = false;
                    }
                    end += 2;
                    continue;
                }
                int advance = advance(cp) + (bold ? 1 : 0);
                if (width + advance > WIDTH && end > 0) {
                    break;
                }
                width += advance;
                if (cp == ' ') {
                    space = end;
                    boldAtSpace = bold;
                }
                end += Character.charCount(cp);
            }
            if (end == remaining.length()) {
                lines.add(remaining);
                break;
            }
            if (space > 0) {
                lines.add(remaining.substring(0, space));
                remaining = remaining.substring(space + 1);
                carriedBold = boldAtSpace;
            } else {
                // Split on code-point boundaries; no clipping or dropped long words/surrogates.
                lines.add(remaining.substring(0, end));
                remaining = remaining.substring(end);
                if (remaining.startsWith(" ")) {
                    remaining = remaining.substring(1);
                }
                carriedBold = bold;
            }
        }
        return lines;
    }

    static int lineWidth(String line) {
        int width = 0;
        boolean bold = false;
        for (int i = 0; i < line.length();) {
            int cp = line.codePointAt(i);
            if (cp == '§' && i + 1 < line.length()) {
                char format = Character.toLowerCase(line.charAt(i + 1));
                if (format == 'l') {
                    bold = true;
                } else if ("0123456789abcdefr".indexOf(format) >= 0) {
                    bold = false;
                }
                i += 2;
                continue;
            }
            width += advance(cp) + (bold ? 1 : 0);
            i += Character.charCount(cp);
        }
        return width;
    }

    /** Vanilla default advances; the bundled Latin/Cyrillic repertoire was measured on 26.3. */
    private static int advance(int cp) {
        return switch (cp) {
            case 0x200c, 0x200d -> 0;
            case ' ', 'I', 't', 'î', '[', ']', '(', ')', '"' -> 4;
            case 'i', '!', '.', ',', ':', ';', '\'' -> 2;
            case 'l', 'ì', 'í', '`' -> 3;
            case 'f', 'k', 'г', 'к', '<', '>', '{', '}' -> 5;
            case 'Д', 'д', 'щ', 'ы' -> 7;
            case 'Ж', 'Ш', 'ю' -> 8;
            case 'Щ' -> 9;
            case 'œ' -> 10;
            case '@', '~', 'Ю', 'Ф', 'ф' -> 8;
            default -> cp >= 32 && cp <= 0x052f ? 6 : 9;
        };
    }

    private record Row(String text, int paragraph, int index, int total) {
    }
}
