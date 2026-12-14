/**
 * 文件作用：定义全站统一的 JSON 响应外壳，约束 code、message、data、requestId 四个字段的结构
 * 所属层次：基础设施（统一响应/异常处理/请求追踪/限流）
 * 代码逻辑：
 * 1. 以 record 声明不可变响应体，泛型 T 承载业务数据，失败场景下 data 固定为 null
 * 2. ok(T) 与 ok() 生成 code 为 "OK"、message 为「成功」的成功响应，无返回值时复用 ok(null)
 * 3. fail(ErrorCode) 取错误码默认文案，fail(ErrorCode, String) 允许覆盖为更具体的提示
 * 4. currentRequestId 优先读 MDC 中 RequestIdFilter 写入的追踪号，读不到时兜底生成 UUID，确保任何响应都带 requestId
 */
package com.campus.notes.common;

import java.util.UUID;

import org.slf4j.MDC;
//record：不可变对象，包含了取值设值函数、自动比值、哈希计算、格式化输出
public record ApiResponse<T>(String code, String message, T data, String requestId) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>("OK", "成功", data, currentRequestId());
    }

    public static <T> ApiResponse<T> ok() {
        return ok(null);
    }

    public static <T> ApiResponse<T> fail(ErrorCode code) {
        return fail(code, code.getDefaultMessage());
    }

    public static <T> ApiResponse<T> fail(ErrorCode code, String message) {
        return new ApiResponse<>(code.name(), message, null, currentRequestId());
    }

    private static String currentRequestId() {
        //MDC — Mapped Diagnostic Context，线程绑定的键值诊断上下文，常用于日志与链路追踪。
        String id = MDC.get(RequestIdFilter.MDC_KEY);
        //如果当前线程的 MDC 里拿不到 requestId，就实时生成一个新的随机 UUID 字符串，避免响应体中出现 null 的 requestId
        return id != null ? id : UUID.randomUUID().toString();
    }
}
