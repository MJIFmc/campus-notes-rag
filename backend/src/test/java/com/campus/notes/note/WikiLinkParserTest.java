package com.campus.notes.note;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WikiLinkParserTest {

    private final WikiLinkParser parser = new WikiLinkParser();

    @Test
    void parsesTargetsAndIgnoresCodeAndDuplicateAliases() {
        String content = """
                [[目标]] [[目标|别名]] [[笔记#标题]] [[课程/高数]]
                `[[行内代码]]`
                ```
                [[围栏代码]]
                ```
                ~~~
                [[波浪线代码]]
                ~~~
                """;

        assertThat(parser.parse(content)).containsExactly("目标", "笔记", "课程/高数");
    }

    @Test
    void returnsEmptyForBlankContent() {
        assertThat(parser.parse(null)).isEmpty();
        assertThat(parser.parse("  \n  ")).isEmpty();
        assertThat(parser.parse("[[]] [[   ]]")).isEmpty();
    }
}
