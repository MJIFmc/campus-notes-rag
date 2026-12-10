/**
 * 文件作用：校验 WikiLinkParser 从 Markdown 正文中提取双链（[[标题]]、[[标题|别名]]、[[笔记#标题]]、[[文件夹/笔记]]）的解析规则。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 直接 new WikiLinkParser() 做不依赖 Spring 与 Mock 的纯单元测试，parser 作为 final 字段在用例间复用。
 * 2. 用 Java 文本块构造同时包含正文链接、行内反引号、三反引号围栏代码块与三个波浪号代码块的样例，断言代码块内的 [[...]] 一律被忽略。
 * 3. 断言带别名（|别名）与带锚点（#标题）的写法都归一化为目标标题，重复目标只保留一次，结果保持出现顺序。
 * 4. 断言传入 null、纯空白内容以及 "[[]] [[   ]]" 这类空目标时返回空列表，避免产生脏链接。
 */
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
