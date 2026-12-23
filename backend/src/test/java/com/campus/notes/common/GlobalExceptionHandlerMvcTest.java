/**
 * 文件作用：通过 MockMvc 验证 GlobalExceptionHandler 在真实 MVC 请求链路中对各类异常最终输出的状态码与统一错误码。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 用 MockMvcBuilders.standaloneSetup(new SampleController()) 并 setControllerAdvice(new GlobalExceptionHandler())，在字段初始化阶段构建不依赖完整容器的 MVC 测试环境。
 * 2. 内部静态 SampleController 提供三个端点：page 参数为 int 的 echo、consumes 限定 JSON 的 json、固定抛 IllegalStateException 的 boom。
 * 3. 参数类型不匹配与不支持的媒体类型均断言返回 400 且 code 为 PARAM_INVALID。
 * 4. 未捕获异常断言降级为 500 且 code 为 INTERNAL_ERROR，验证兜底分支不会泄露堆栈。
 */
package com.campus.notes.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

class GlobalExceptionHandlerMvcTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new SampleController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void typeMismatchResolvesToParamInvalid() throws Exception {
        mockMvc.perform(get("/sample/echo").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void unsupportedMediaTypeResolvesToParamInvalid() throws Exception {
        mockMvc.perform(post("/sample/json").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void unexpectedExceptionStillMapsToInternalError() throws Exception {
        mockMvc.perform(get("/sample/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));
    }

    @Test
    void oversizedUploadMapsToPayloadTooLarge() throws Exception {
        mockMvc.perform(get("/sample/upload-too-large"))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("PAYLOAD_TOO_LARGE"))
                .andExpect(jsonPath("$.message").value("上传内容超过大小限制"));
    }

    @RestController
    static class SampleController {

        @GetMapping("/sample/echo")
        String echo(@RequestParam int page) {
            return String.valueOf(page);
        }

        @PostMapping(value = "/sample/json", consumes = MediaType.APPLICATION_JSON_VALUE)
        String json(@RequestBody String body) {
            return body;
        }

        @GetMapping("/sample/boom")
        String boom() {
            throw new IllegalStateException("boom");
        }

        @GetMapping("/sample/upload-too-large")
        String uploadTooLarge() {
            throw new MaxUploadSizeExceededException(20L * 1024 * 1024);
        }
    }
}
