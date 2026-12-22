/**
 * 文件作用：用可控时钟与真实 EasyCaptcha 生成逻辑验证 CaptchaService 的验证码语义（生成格式、字符集、一次性、过期、清理）。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 生成语义：next() 返回 UUID captchaId 与 "data:image/png;base64," 前缀图片；字符集只含 2-9 与 A-Z（无 0/1/I/L/O），固定 4 位。
 * 2. 校验语义：正确答案通过；输入小写也能通过（大小写不敏感）；错误答案、未知 captchaId、空白输入都失败。
 * 3. 一次性语义：无论校验成功还是失败，条目都被消费，同一 captchaId 重放必失败。
 * 4. 过期语义：MutableClock 前进超过 5 分钟后 verify 失败；next() 触发惰性清理后过期条目被移除。
 */
package com.campus.notes.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.campus.notes.auth.dto.CaptchaResponse;

class CaptchaServiceTest {

    private static final Instant START = Instant.parse("2026-12-23T00:00:00Z");

    @Test
    void nextReturnsDataUriImageAndId() {
        CaptchaService service = new CaptchaService(Clock.fixed(START, ZoneOffset.UTC));

        CaptchaResponse response = service.next();

        assertThat(response.captchaId()).isNotBlank();
        assertThat(response.image()).startsWith("data:image/png;base64,");
    }

    @Test
    void generatedAnswersUseUnambiguousAlphanumericCharset() {
        CaptchaService service = new CaptchaService(Clock.fixed(START, ZoneOffset.UTC));

        Set<Character> seen = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            CaptchaResponse response = service.next();
            String answer = service.peekAnswer(response.captchaId());
            assertThat(answer).hasSize(CaptchaService.CODE_LENGTH);
            answer.chars().forEach(c -> seen.add((char) c));
        }

        // 允许集合：数字 2-9 与大写字母 A-Z，但不含易混淆的 I/L/O（0/1 天然不在数字集内）
        Set<Character> allowed = new HashSet<>();
        for (char c = '2'; c <= '9'; c++) {
            allowed.add(c);
        }
        for (char c = 'A'; c <= 'Z'; c++) {
            allowed.add(c);
        }
        allowed.remove('I');
        allowed.remove('L');
        allowed.remove('O');
        assertThat(allowed).containsAll(seen);
        assertThat(seen).isNotEmpty();
    }

    @Test
    void verifyAcceptsAnswerCaseInsensitively() {
        CaptchaService service = new CaptchaService(Clock.fixed(START, ZoneOffset.UTC));
        CaptchaResponse response = service.next();
        String answer = service.peekAnswer(response.captchaId());

        assertThat(service.verify(response.captchaId(), answer)).isTrue();
    }

    @Test
    void verifyAcceptsLowercaseInput() {
        CaptchaService service = new CaptchaService(Clock.fixed(START, ZoneOffset.UTC));
        CaptchaResponse response = service.next();
        String answer = service.peekAnswer(response.captchaId());

        assertThat(service.verify(response.captchaId(), answer.toLowerCase())).isTrue();
    }

    @Test
    void verifyRejectsWrongAnswerAndConsumesEntry() {
        CaptchaService service = new CaptchaService(Clock.fixed(START, ZoneOffset.UTC));
        CaptchaResponse response = service.next();
        String answer = service.peekAnswer(response.captchaId());

        // 错误答案：失败，且条目被消费
        assertThat(service.verify(response.captchaId(), "ZZZZ")).isFalse();
        // 重放正确答案：已作废
        assertThat(service.verify(response.captchaId(), answer)).isFalse();
    }

    @Test
    void verifyIsSingleUseEvenOnSuccess() {
        CaptchaService service = new CaptchaService(Clock.fixed(START, ZoneOffset.UTC));
        CaptchaResponse response = service.next();
        String answer = service.peekAnswer(response.captchaId());

        assertThat(service.verify(response.captchaId(), answer)).isTrue();
        assertThat(service.verify(response.captchaId(), answer)).isFalse();
    }

    @Test
    void verifyRejectsUnknownIdAndBlankInput() {
        CaptchaService service = new CaptchaService(Clock.fixed(START, ZoneOffset.UTC));
        CaptchaResponse response = service.next();

        assertThat(service.verify("missing-id", "ABCD")).isFalse();
        assertThat(service.verify(response.captchaId(), " ")).isFalse();
        assertThat(service.verify(null, "ABCD")).isFalse();
        assertThat(service.verify(response.captchaId(), null)).isFalse();
    }

    @Test
    void verifyFailsAfterExpiry() {
        MutableClock clock = new MutableClock(START);
        CaptchaService service = new CaptchaService(clock);
        CaptchaResponse response = service.next();
        String answer = service.peekAnswer(response.captchaId());

        clock.advance(Duration.ofMinutes(5).plusSeconds(1));

        assertThat(service.verify(response.captchaId(), answer)).isFalse();
    }

    @Test
    void nextPurgesExpiredEntries() {
        MutableClock clock = new MutableClock(START);
        CaptchaService service = new CaptchaService(clock);
        CaptchaResponse response = service.next();

        clock.advance(Duration.ofMinutes(6));
        service.next();

        // 过期条目已被惰性清理
        assertThat(service.peekAnswer(response.captchaId())).isNull();
    }

    private static final class MutableClock extends Clock {
        private Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
