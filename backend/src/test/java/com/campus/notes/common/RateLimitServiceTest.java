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
