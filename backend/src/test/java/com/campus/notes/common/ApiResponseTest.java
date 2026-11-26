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
