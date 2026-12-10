/**
 * 文件作用：验证 MarkdownChunker 对 Markdown 笔记的分块行为，确保标题路径拼接、长度上限切分与空内容处理符合索引预期。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 实例字段直接 new MarkdownChunker() 后调用 chunk(...)，不启动 Spring 容器、不依赖数据库。
 * 2. ignoresFrontmatterAndBuildsHeadingPath 用文本块构造含 YAML frontmatter 与两级标题的文档，断言只产出 2 个分块且 heading 为 "Root" 与 "Root > Child"，即 frontmatter 被丢弃、父级标题逐级拼接。
 * 3. splitsLongParagraphWithSmallOverlap 传入 1500 字符长段落，断言分块数大于 1、每块长度不超过 900，且相邻两块首尾存在 80 字符重叠。
 * 4. groupsShortParagraphsUpToTheChunkLimit 用 5 段 250 字符短段落验证短段落会合并到接近上限，结果切成 2 块且首块长度落在 700~900。
 * 5. returnsNoChunksForEmptyOrFrontmatterOnlyContent 覆盖空串、纯空白、仅 frontmatter 三种边界，断言返回空列表。
 */
package com.campus.notes.rag;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class MarkdownChunkerTest {

    private final MarkdownChunker chunker = new MarkdownChunker();

    @Test
    void ignoresFrontmatterAndBuildsHeadingPath() {
        String markdown = """
                ---
                tags: [java]
                ---
                # Root
                Intro paragraph.

                ## Child
                Child paragraph.
                """;

        List<MarkdownChunker.Chunk> chunks = chunker.chunk(markdown);

        assertThat(chunks).hasSize(2);
        assertThat(chunks.get(0).heading()).isEqualTo("Root");
        assertThat(chunks.get(0).content()).isEqualTo("Intro paragraph.");
        assertThat(chunks.get(1).heading()).isEqualTo("Root > Child");
        assertThat(chunks.get(1).content()).isEqualTo("Child paragraph.");
    }

    @Test
    void splitsLongParagraphWithSmallOverlap() {
        String paragraph = "a".repeat(1500);

        List<MarkdownChunker.Chunk> chunks = chunker.chunk("## Topic\n" + paragraph);

        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks).allSatisfy(chunk -> {
            assertThat(chunk.heading()).isEqualTo("Topic");
            assertThat(chunk.content().length()).isLessThanOrEqualTo(900);
        });
        assertThat(chunks.get(0).content().substring(800 - 80))
                .isEqualTo(chunks.get(1).content().substring(0, 80));
    }

    @Test
    void groupsShortParagraphsUpToTheChunkLimit() {
        String paragraph = "b".repeat(250);
        String markdown = "# Notes\n\n" + String.join("\n\n",
                paragraph, paragraph, paragraph, paragraph, paragraph);

        List<MarkdownChunker.Chunk> chunks = chunker.chunk(markdown);

        assertThat(chunks).hasSize(2);
        assertThat(chunks.get(0).content().length()).isBetween(700, 900);
    }

    @Test
    void returnsNoChunksForEmptyOrFrontmatterOnlyContent() {
        assertThat(chunker.chunk("")).isEmpty();
        assertThat(chunker.chunk("   \n\n")).isEmpty();
        assertThat(chunker.chunk("---\ntitle: empty\n---\n")).isEmpty();
    }
}
