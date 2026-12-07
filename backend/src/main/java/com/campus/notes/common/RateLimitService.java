package com.campus.notes.common;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.stereotype.Service;

@Service
public class RateLimitService {

    public enum Action {
        AI_CHAT(10, Duration.ofMinutes(1)),
        RAG_SEARCH(30, Duration.ofMinutes(1)),
        RAG_REINDEX(1, Duration.ofMinutes(5));

        private final int limit;
        private final long windowMillis;

        Action(int limit, Duration window) {
            this.limit = limit;
            this.windowMillis = window.toMillis();
        }

        int limit() {
            return limit;
        }

        long windowMillis() {
            return windowMillis;
        }
    }

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;

    public RateLimitService() {
        this(Clock.systemUTC());
    }

    RateLimitService(Clock clock) {
        this.clock = clock;
    }

    /**
     * Fixed-window counter scoped to one user and one action.
     *
     * @return true when the call is within the limit, false when it should be rejected
     */
    public boolean tryAcquire(Long userId, Action action) {
        long now = clock.millis();
        String key = userId + ":" + action.name();
        AtomicBoolean allowed = new AtomicBoolean(false);
        windows.compute(key, (ignored, window) -> {
            if (window == null || now - window.startMillis() >= action.windowMillis()) {
                allowed.set(true);
                return new Window(now, 1);
            }
            if (window.count() >= action.limit()) {
                return window;
            }
            allowed.set(true);
            return new Window(window.startMillis(), window.count() + 1);
        });
        return allowed.get();
    }

    private record Window(long startMillis, int count) {
    }
}
