/**
 * 文件作用：实现图像验证码的生成与一次性校验，为登录/注册提供人机校验能力。
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. next() 用 EasyCaptcha（Apache-2.0，自带字体、零传递依赖）生成 4 位"数字+大写字母"验证码图片，
 *    字符集已剔除 0/1/I/L/O 等易混淆字符；以 UUID 作为 captchaId，答案与过期时间存入内存 Map，
 *    返回 CaptchaResponse（captchaId + PNG base64 data URI），前端直接用 <img> 展示。
 * 2. verify() 先用 ConcurrentHashMap.remove 原子取出条目（天然一次性：无论校验对错，条目立即消费），
 *    再判断是否过期，最后把用户输入 trim + 转大写后与答案比较（大小写不敏感）。
 * 3. 每次 next() 惰性清理过期条目并设置容量上限保护，防止被刷爆内存；不引入 Redis、无数据库迁移。
 * 4. 时钟由构造器注入（默认系统 UTC），包级私有构造便于测试用可控时钟验证过期语义，风格对齐 RateLimitService。
 */
package com.campus.notes.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.campus.notes.auth.dto.CaptchaResponse;
import com.wf.captcha.SpecCaptcha;
import com.wf.captcha.base.Captcha;

@Service
public class CaptchaService {

    static final int CODE_LENGTH = 4;
    private static final int IMAGE_WIDTH = 130;
    private static final int IMAGE_HEIGHT = 48;
    private static final Duration TIME_TO_LIVE = Duration.ofMinutes(5);
    // 防滥用上限：正常用户同时挂起的验证码远低于此值；配合验证码接口按 IP 限流，正常情况不会触达。
    private static final int MAX_PENDING_ENTRIES = 8192;

    private final Map<String, Entry> pending = new ConcurrentHashMap<>();
    private final Clock clock;

    public CaptchaService() {
        this(Clock.systemUTC());
    }

    CaptchaService(Clock clock) {
        this.clock = clock;
    }

    // 生成验证码：返回 captchaId 与 base64 图片，答案只留在服务端
    public CaptchaResponse next() {
        purgeExpired();

        SpecCaptcha captcha = new SpecCaptcha(IMAGE_WIDTH, IMAGE_HEIGHT, CODE_LENGTH);
        captcha.setCharType(Captcha.TYPE_NUM_AND_UPPER);
        // text() 先生成答案，toBase64() 渲染同一份答案（库内部复用已生成的字符）
        String answer = captcha.text();
        String image = captcha.toBase64();

        String captchaId = UUID.randomUUID().toString();
        pending.put(captchaId, new Entry(answer, clock.instant().plus(TIME_TO_LIVE)));
        return new CaptchaResponse(captchaId, image);
    }

    // 校验验证码：一次性消费，成功与失败都会作废该 captchaId
    public boolean verify(String captchaId, String input) {
        if (captchaId == null || captchaId.isBlank() || input == null || input.isBlank()) {
            return false;
        }
        Entry entry = pending.remove(captchaId);
        if (entry == null || clock.instant().isAfter(entry.expiresAt())) {
            return false;
        }
        return entry.answer().equals(input.trim().toUpperCase(Locale.ROOT));
    }

    // 仅测试使用：读取指定 captchaId 的答案，不消费条目
    String peekAnswer(String captchaId) {
        Entry entry = pending.get(captchaId);
        return entry == null ? null : entry.answer();
    }

    private void purgeExpired() {
        Instant now = clock.instant();
        pending.values().removeIf(entry -> now.isAfter(entry.expiresAt()));
        if (pending.size() >= MAX_PENDING_ENTRIES) {
            pending.clear();
        }
    }

    private record Entry(String answer, Instant expiresAt) {
    }
}
