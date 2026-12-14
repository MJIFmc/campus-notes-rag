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

    // 无参构造，IOC也会默认调用这个，默认使用 Clock.systemUTC()
    public RateLimitService() {
        this(Clock.systemUTC());
    }

    //私有的类，没有@Autowired，主要是留给同包下的单元测试调用的。测试时可以传入固定的时间或可控的 Clock
    RateLimitService(Clock clock) {
        this.clock = clock;
    }

    /**
     * Fixed-window counter scoped to one user and one action.
     *
     * @return true when the call is within the limit, false when it should be rejected
     */
    public boolean tryAcquire(Long userId, Action action) {
        //clock是当前的系统时间，上面在无参构造中赋值了
        long now = clock.millis();
        String key = userId + ":" + action.name();
        //AtomicBoolean：Java发布的线程安全布尔值，不需要自己额外加锁。另外由于后面要使用lambda，而lambda不能修改外部变量的值，这里处理成对象就可以在lambda中修改了
        AtomicBoolean allowed = new AtomicBoolean(false);

        windows.compute(key, (ignored, window) -> {
            //窗口还没建立（用户第一次调用），窗口已经过期
            if (window == null || now - window.startMillis() >= action.windowMillis()) {
                allowed.set(true);//放行
                return new Window(now, 1);  //创建一个新的窗口
            }
            //窗口未过期，但是计数已经超过上线
            if (window.count() >= action.limit()) {
                //保持拒绝，返回当前Windows
                return window;
            }
            allowed.set(true);
            return new Window(window.startMillis(), window.count() + 1);
        });
        return allowed.get();
    }

    //record：不可变对象，包含了取值设值函数、自动比值、哈希计算、格式化输出
    private record Window(long startMillis, int count) {
    }
}
