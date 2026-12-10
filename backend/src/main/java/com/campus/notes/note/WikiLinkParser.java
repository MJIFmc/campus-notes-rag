/**
 * 文件作用：Markdown 正文中的 Wiki 链接解析器，从笔记内容里提取去重后的 [[目标]] 引用
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. 先用 FENCED_CODE 与 INLINE_CODE 正则把围栏代码块、行内代码替换为空格，避免把代码示例误识别成链接。
 * 2. 再用 LINK 正则匹配 [[...]] 片段，内容限制 1~300 字符且不含换行，防止异常超长匹配。
 * 3. 对每个匹配按 | 切掉显示别名、按 # 切掉锚点，仅保留纯目标标题并 trim。
 * 4. 使用 LinkedHashSet 去重并保持出现顺序，空标题直接丢弃，最终返回不可变列表。
 */
package com.campus.notes.note;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

@Component
public class WikiLinkParser {

    private static final Pattern LINK = Pattern.compile("\\[\\[([^\\[\\]\\n]{1,300})\\]\\]");
    private static final Pattern FENCED_CODE = Pattern.compile("(?s)```.*?```|~~~.*?~~~");
    private static final Pattern INLINE_CODE = Pattern.compile("`[^`\\n]*`");

    public List<String> parse(String contentMd) {
        if (contentMd == null || contentMd.isBlank()) {
            return List.of();
        }
        String withoutFences = FENCED_CODE.matcher(contentMd).replaceAll(" ");
        String withoutCode = INLINE_CODE.matcher(withoutFences).replaceAll(" ");
        Matcher matcher = LINK.matcher(withoutCode);
        LinkedHashSet<String> targets = new LinkedHashSet<>();
        while (matcher.find()) {
            String raw = matcher.group(1);
            String target = raw.split("\\|", 2)[0].split("#", 2)[0].trim();
            if (!target.isEmpty()) {
                targets.add(target);
            }
        }
        return List.copyOf(targets);
    }
}
