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
