package com.campus.notes.user;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;

public final class UsernamePolicy {

    public static final int MIN_LENGTH = 3;
    public static final int MAX_LENGTH = 50;

    private static final Pattern ALLOWED = Pattern.compile("^[A-Za-z0-9_]{" + MIN_LENGTH + "," + MAX_LENGTH + "}$");

    private static final Set<String> RESERVED = Set.of(
            "admin",
            "administrator",
            "root",
            "system",
            "support",
            "moderator",
            "superadmin");

    private UsernamePolicy() {
    }

    public static String normalize(String rawUsername) {
        String username = rawUsername == null ? "" : rawUsername.trim();
        if (username.length() < MIN_LENGTH || username.length() > MAX_LENGTH) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "用户名长度需为 3-50 个字符");
        }
        if (!ALLOWED.matcher(username).matches()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "用户名只能包含字母、数字、下划线");
        }
        if (RESERVED.contains(username.toLowerCase(Locale.ROOT))) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "该用户名不可用");
        }
        return username;
    }
}
