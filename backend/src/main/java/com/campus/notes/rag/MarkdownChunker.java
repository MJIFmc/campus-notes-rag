/**
 * 文件作用：把一篇 Markdown 笔记切分成带标题路径的语义块，作为向量化与检索的最小单位。
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. chunk() 先统一换行符并去除 BOM 与 YAML frontmatter，再逐行交给内部 Collector 处理，空文档直接返回空列表。
 * 2. Collector 用长度 7 的 headings 数组维护标题栈（同级或更高级标题覆盖并清空下级），拼成“一级 > 二级”形式的 heading，并识别 ``` / ~~~ 围栏，围栏内不解析标题。
 * 3. 段落按空行刷出并累积进 group，超过 MAX_CHUNK_LENGTH=900 时先落盘当前 group；超长段落按 LONG_CHUNK_LENGTH=800 切分并保留 OVERLAP_LENGTH=80 重叠。
 * 4. 全程受 MAX_CHUNKS=200 上限约束，块总数达标后 accept/emit 直接短路，避免异常文档耗尽内存。
 * 5. 最终产出 Chunk(heading, content) record 列表，heading 可为 null 表示未归属任何标题。
 */
package com.campus.notes.rag;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;

@Component
public class MarkdownChunker {

    private static final int MAX_CHUNK_LENGTH = 900;
    private static final int LONG_CHUNK_LENGTH = 800;
    private static final int OVERLAP_LENGTH = 80;
    private static final int MAX_CHUNKS = 200;
    private static final Pattern HEADING = Pattern.compile(
            "^(#{1,6})[ \\t]+(.+?)(?:[ \\t]+#+)?[ \\t]*$");

    public List<Chunk> chunk(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return List.of();
        }
        String normalized = markdown.replace("\r\n", "\n").replace('\r', '\n');
        Collector collector = new Collector();
        for (String line : stripFrontmatter(normalized).split("\n", -1)) {
            collector.accept(line);
            if (collector.isFull()) {
                break;
            }
        }
        collector.finish();
        return List.copyOf(collector.chunks);
    }

    private static String stripFrontmatter(String markdown) {
        String text = markdown.startsWith("﻿") ? markdown.substring(1) : markdown;
        String[] lines = text.split("\n", -1);
        if (lines.length == 0 || !"---".equals(lines[0].trim())) {
            return text;
        }
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if ("---".equals(line) || "...".equals(line)) {
                return String.join("\n", List.of(lines).subList(i + 1, lines.length));
            }
        }
        return text;
    }

    private static String updateHeadings(String[] headings, int level, String title) {
        headings[level] = title;
        for (int i = level + 1; i < headings.length; i++) {
            headings[i] = null;
        }
        String path = IntStream.range(1, headings.length)
                .mapToObj(i -> headings[i])
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining(" > "));
        return path.isEmpty() ? null : path;
    }

    public record Chunk(String heading, String content) {
    }

    private static final class Collector {
        private final List<Chunk> chunks = new ArrayList<>();
        private final String[] headings = new String[7];
        private final StringBuilder paragraph = new StringBuilder();
        private final StringBuilder group = new StringBuilder();
        private String heading;
        private boolean inFence;

        void accept(String line) {
            if (isFull()) {
                return;
            }
            String trimmed = line.trim();
            if (isFence(trimmed)) {
                inFence = !inFence;
                appendLine(line);
                return;
            }
            Matcher headingMatcher = inFence ? null : HEADING.matcher(line);
            if (headingMatcher != null && headingMatcher.matches()) {
                flushParagraph();
                flushGroup();
                heading = updateHeadings(headings, headingMatcher.group(1).length(),
                        headingMatcher.group(2).trim());
            } else if (trimmed.isEmpty() && !inFence) {
                flushParagraph();
            } else {
                appendLine(line);
            }
        }

        void finish() {
            flushParagraph();
            flushGroup();
        }

        boolean isFull() {
            return chunks.size() >= MAX_CHUNKS;
        }

        private void appendLine(String line) {
            if (!paragraph.isEmpty()) {
                paragraph.append('\n');
            }
            paragraph.append(line);
        }

        private void flushParagraph() {
            String value = paragraph.toString().trim();
            paragraph.setLength(0);
            if (value.isEmpty() || isFull()) {
                return;
            }
            if (value.length() > MAX_CHUNK_LENGTH) {
                flushGroup();
                splitLongParagraph(value);
                return;
            }
            int separatorLength = group.isEmpty() ? 0 : 2;
            if (!group.isEmpty()
                    && group.length() + separatorLength + value.length() > MAX_CHUNK_LENGTH) {
                flushGroup();
            }
            if (!group.isEmpty()) {
                group.append("\n\n");
            }
            group.append(value);
        }

        private void splitLongParagraph(String value) {
            int start = 0;
            while (start < value.length() && !isFull()) {
                int remaining = value.length() - start;
                int end = remaining > MAX_CHUNK_LENGTH
                        ? Math.min(start + LONG_CHUNK_LENGTH, value.length())
                        : value.length();
                emit(value.substring(start, end).trim());
                if (end == value.length()) {
                    break;
                }
                start = Math.max(start + 1, end - OVERLAP_LENGTH);
            }
        }

        private void flushGroup() {
            if (!group.isEmpty()) {
                emit(group.toString());
                group.setLength(0);
            }
        }

        private void emit(String content) {
            if (!isFull() && content != null && !content.isBlank()) {
                chunks.add(new Chunk(heading, content));
            }
        }

        private static boolean isFence(String trimmedLine) {
            return trimmedLine.startsWith("```") || trimmedLine.startsWith("~~~");
        }
    }
}
