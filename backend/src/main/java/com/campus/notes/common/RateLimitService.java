/**
 * 文件作用：基于内存的固定窗口计数器，按「用户 + 操作类型」限制 AI 对话、RAG 检索与重建索引的调用频率
 * 所属层次：基础设施（统一响应/异常处理/请求追踪/限流）
 * 代码逻辑：
 * 1. 内部枚举 Action 定义各操作阈值与窗口：AI_CHAT 每分钟 10 次、RAG_SEARCH 每分钟 30 次、RAG_REINDEX 每 5 分钟 1 次
 * 2. tryAcquire 以 userId + ":" + action.name() 为 key，在 ConcurrentHashMap 上用 compute 做原子读改写，避免并发计数超发
 * 3. 窗口已过期（now - startMillis 达到窗口长度）则重置计数为 1 并放行；未过期且计数已达 limit 则原样返回旧窗口并拒绝
 * 4. 通过 AtomicBoolean 把 lambda 内的放行结论传出；record Window 保存窗口起点与计数
 * 5. 时钟由构造器注入（默认 Clock.systemUTC()），包级私有构造便于测试操控时间；计数仅存本机内存，多实例部署不共享
 */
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
