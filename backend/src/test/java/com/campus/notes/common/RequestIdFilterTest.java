/**
 * 文件作用：验证 RequestIdFilter 在一次请求内写入请求 ID 响应头、绑定 MDC 供日志追踪，并在请求结束后清理 ThreadLocal。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 直接实例化 RequestIdFilter，配合 MockHttpServletRequest / MockHttpServletResponse 调用 doFilter，不启动 Web 容器。
 * 2. FilterChain 用 lambda 实现，在链路执行瞬间用 AtomicBoolean 记录 MDC 中是否存在 RequestIdFilter.MDC_KEY，从而断言 ID 在业务处理期间可见。
 * 3. 链路返回后断言响应头 RequestIdFilter.HEADER 非空，且 MDC 中的值已被清理，防止线程池复用导致请求 ID 串号。
 */
package com.campus.notes.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.FilterChain;

class RequestIdFilterTest {

    @Test
    void addsHeaderAndMdcAndClearsAfter() throws Exception {
        RequestIdFilter filter = new RequestIdFilter();
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean sawMdc = new AtomicBoolean(false);

        FilterChain chain = (req, res) -> sawMdc.set(MDC.get(RequestIdFilter.MDC_KEY) != null);
        filter.doFilter(request, response, chain);

        assertThat(sawMdc).isTrue();
        assertThat(response.getHeader(RequestIdFilter.HEADER)).isNotBlank();
        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
    }
}
