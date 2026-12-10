/**
 * 文件作用：用可控时钟验证 RateLimitService 在固定时间窗口内的限流判定，包括超限拒绝、用户与动作维度隔离、窗口过期后恢复。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 注入 Clock.fixed(START, ZoneOffset.UTC) 构造 RateLimitService，固定当前时间使限流窗口判定可重复。
 * 2. 首个用例在配额为 1 时断言同一用户同一 Action 第二次调用返回 false，而不同用户或不同 Action 仍返回 true，验证按用户与动作分别计数。
 * 3. 第二个用例使用内部自定义 MutableClock 推进 5 分钟，断言窗口滑动（或重置）后同一 key 重新放行。
 * 4. 内部静态类 MutableClock 继承 Clock，仅实现 getZone / withZone / instant，通过 advance 方法手动前移时间，避免测试中 sleep。
 */
package com.campus.notes.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.campus.notes.common.RateLimitService.Action;

class RateLimitServiceTest {

    private static final Instant START = Instant.parse("2026-11-30T00:00:00Z");

    @Test
    void deniesTheSecondCallWhenTheLimitIsOne() {
        RateLimitService limiter = new RateLimitService(Clock.fixed(START, ZoneOffset.UTC));

        assertThat(limiter.tryAcquire(1L, Action.RAG_REINDEX)).isTrue();
        assertThat(limiter.tryAcquire(1L, Action.RAG_REINDEX)).isFalse();

        assertThat(limiter.tryAcquire(2L, Action.RAG_REINDEX)).isTrue();
        assertThat(limiter.tryAcquire(1L, Action.AI_CHAT)).isTrue();
    }

    @Test
    void allowsAgainAfterTheWindowElapses() {
        MutableClock clock = new MutableClock(START);
        RateLimitService limiter = new RateLimitService(clock);

        assertThat(limiter.tryAcquire(1L, Action.RAG_REINDEX)).isTrue();
        assertThat(limiter.tryAcquire(1L, Action.RAG_REINDEX)).isFalse();

        clock.advance(Duration.ofMinutes(5));

        assertThat(limiter.tryAcquire(1L, Action.RAG_REINDEX)).isTrue();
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
