/**
 * 文件作用：验证统一响应体 ApiResponse 的静态工厂方法 ok / fail 是否按约定填充 code、message、data 与 requestId。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. ok 用例断言成功响应 code 固定为 OK、data 原样携带，并且 requestId 非空。
 * 2. fail 用例传入 ErrorCode.PARAM_INVALID，断言 code 与默认中文文案「参数不合法」均取自枚举。
 * 3. 同时断言失败场景 data 为 null、requestId 非空，确保成功与失败两种响应结构一致。
 */
package com.campus.notes.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ApiResponseTest {

    @Test
    void okCarriesDataAndRequestId() {
        ApiResponse<String> response = ApiResponse.ok("x");
        assertThat(response.code()).isEqualTo("OK");
        assertThat(response.data()).isEqualTo("x");
        assertThat(response.requestId()).isNotBlank();
    }

    @Test
    void failUsesErrorCode() {
        ApiResponse<Void> response = ApiResponse.fail(ErrorCode.PARAM_INVALID);
        assertThat(response.code()).isEqualTo("PARAM_INVALID");
        assertThat(response.message()).isEqualTo("参数不合法");
        assertThat(response.data()).isNull();
        assertThat(response.requestId()).isNotBlank();
    }
}
