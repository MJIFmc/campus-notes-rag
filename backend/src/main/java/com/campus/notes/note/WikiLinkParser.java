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
