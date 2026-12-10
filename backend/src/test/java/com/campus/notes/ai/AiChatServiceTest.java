/**
 * 文件作用：以 Mockito 单元测试验证 AiChatService 的检索增强问答流程、提示词裁剪与异常降级行为。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 用 @Mock 模拟 RagSearchService，用内部类 FakeChatClient 记录 systemPrompt、userPrompt 与调用次数，隔离真实大模型调用。
 * 2. 覆盖检索结果为空时直接返回「笔记中没有找到相关内容」且不调用模型，并校验 search 的 userId、问题与 topK 参数被原样透传。
 * 3. 校验顺序编号来源、来源字段（标题/章节/内容）截断并追加省略号、系统与用户提示词长度上限，以及答案首尾空白清理。
 * 4. 校验模型抛异常与空回答统一转换为 BusinessException(INTERNAL_ERROR) 的可读文案，且不泄露底层异常详情。
 * 5. 校验 settings() 仅返回 provider/baseUrl/model 与 configured 布尔值，不暴露真实 API Key，也不触发检索或模型调用。
 */
package com.campus.notes.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.campus.notes.ai.dto.AiChatResponse;
import com.campus.notes.ai.dto.AiSettingsResponse;
import com.campus.notes.ai.dto.AiSourceResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.rag.RagSearchService;
import com.campus.notes.rag.dto.RagSearchResponse;
import com.campus.notes.rag.dto.RagSearchResultResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiChatServiceTest {

    private static final long USER_ID = 9L;

    @Mock
    RagSearchService ragSearchService;

    @Test
    void returnsNoSourceAnswerWithoutCallingTheModel() {
        FakeChatClient chatClient = new FakeChatClient();
        AiChatService service = service(chatClient, "test-only-key");
        when(ragSearchService.search(USER_ID, "相关问题", 5))
                .thenReturn(new RagSearchResponse(List.of()));

        AiChatResponse response = service.ask(USER_ID, "  相关问题  ", null);

        assertThat(response.answer()).isEqualTo("笔记中没有找到相关内容");
        assertThat(response.sources()).isEmpty();
        assertThat(chatClient.calls).isZero();
        verify(ragSearchService).search(USER_ID, "相关问题", 5);
    }

    @Test
    void buildsNumberedPromptsAndReturnsAnswerWithSources() {
        FakeChatClient chatClient = new FakeChatClient();
        chatClient.answer = "  根据笔记，答案是 A。[1]  ";
        AiChatService service = service(chatClient, "test-only-key");
        String longContent = "x".repeat(1300);
        when(ragSearchService.search(USER_ID, "答案是什么", 2))
                .thenReturn(new RagSearchResponse(List.of(
                        new RagSearchResultResponse(11L, "Java 笔记", "Stream", longContent, 0.9),
                        new RagSearchResultResponse(12L, "算法笔记", "排序", "补充内容", 0.8))));

        AiChatResponse response = service.ask(USER_ID, "答案是什么", 2);

        assertThat(response.answer()).isEqualTo("根据笔记，答案是 A。[1]");
        assertThat(response.sources()).containsExactly(
                new AiSourceResponse(11L, "Java 笔记", "Stream", 0.9),
                new AiSourceResponse(12L, "算法笔记", "排序", 0.8));
        assertThat(chatClient.calls).isEqualTo(1);
        assertThat(chatClient.systemPrompt)
                .contains("只能依据", "[1]", "不足以回答", "不得使用外部知识");
        assertThat(chatClient.userPrompt)
                .contains("[1]", "标题：Java 笔记", "章节：Stream")
                .contains("[2]", "标题：算法笔记", "内容：补充内容")
                .contains("问题：答案是什么")
                .contains("x".repeat(1200) + "…")
                .doesNotContain("x".repeat(1201));
    }

    @Test
    void capsAnswerSourceFieldsAndTotalPromptLength() {
        FakeChatClient chatClient = new FakeChatClient();
        chatClient.answer = "y".repeat(9000);
        AiChatService service = service(chatClient, "test-only-key");
        String longTitle = "t".repeat(300);
        String longHeading = "h".repeat(300);
        String longContent = "c".repeat(1300);
        List<RagSearchResultResponse> results = java.util.stream.LongStream.rangeClosed(1, 10)
                .mapToObj(id -> new RagSearchResultResponse(
                        id, longTitle, longHeading, longContent, 0.9))
                .toList();
        when(ragSearchService.search(USER_ID, "问题", 10))
                .thenReturn(new RagSearchResponse(results));

        AiChatResponse response = service.ask(USER_ID, "问题", 10);

        assertThat(response.answer()).hasSize(8000);
        assertThat(response.sources()).hasSizeLessThanOrEqualTo(10).allSatisfy(source -> {
            assertThat(source.title()).hasSize(201).endsWith("…");
            assertThat(source.heading()).hasSize(201).endsWith("…");
        });
        assertThat(response.sources()).hasSizeLessThan(10);
        assertThat(chatClient.userPrompt.length()).isLessThanOrEqualTo(12000);
        assertThat(chatClient.userPrompt).contains("问题：问题");
        for (int index = 1; index <= response.sources().size(); index++) {
            assertThat(chatClient.userPrompt).contains("[" + index + "]");
        }
        assertThat(chatClient.userPrompt)
                .doesNotContain("[" + (response.sources().size() + 1) + "]\n");
    }

    @Test
    void modelFailuresAndBlankAnswersBecomeReadableErrors() {
        FakeChatClient chatClient = new FakeChatClient();
        chatClient.answer = " ";
        AiChatService service = service(chatClient, "test-only-key");
        when(ragSearchService.search(USER_ID, "问题", 5))
                .thenReturn(new RagSearchResponse(List.of(
                        new RagSearchResultResponse(11L, "标题", "章节", "内容", 0.9))));

        assertThatThrownBy(() -> service.ask(USER_ID, "问题", null))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INTERNAL_ERROR);
                    assertThat(ex.getMessage()).isEqualTo("AI 服务返回了空回答，请稍后重试");
                });

        chatClient.failure = new IllegalStateException("provider-secret-details");
        assertThatThrownBy(() -> service.ask(USER_ID, "问题", null))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INTERNAL_ERROR);
                    assertThat(ex.getMessage()).isEqualTo("AI 服务暂时不可用，请稍后重试");
                    assertThat(ex.getMessage()).doesNotContain("provider-secret-details");
                });
    }

    @Test
    void settingsExposeConfigurationButOnlyReportWhetherKeyIsConfigured() {
        FakeChatClient chatClient = new FakeChatClient();
        AiSettingsResponse unconfigured = service(chatClient, " ").settings();
        AiSettingsResponse configured = service(chatClient, "test-only-key").settings();

        assertThat(unconfigured.provider()).isEqualTo("deepseek");
        assertThat(unconfigured.baseUrl()).isEqualTo("https://api.deepseek.com");
        assertThat(unconfigured.model()).isEqualTo("deepseek-chat");
        assertThat(unconfigured.configured()).isFalse();
        assertThat(configured.configured()).isTrue();
        assertThat(chatClient.calls).isZero();
        verifyNoInteractions(ragSearchService);
    }

    private AiChatService service(AiChatClient chatClient, String apiKey) {
        AiProperties properties = new AiProperties();
        properties.setApiKey(apiKey);
        return new AiChatService(ragSearchService, chatClient, properties);
    }

    private static final class FakeChatClient implements AiChatClient {
        private String answer = "测试回答";
        private RuntimeException failure;
        private String systemPrompt;
        private String userPrompt;
        private int calls;

        @Override
        public String chat(String systemPrompt, String userPrompt) {
            calls++;
            this.systemPrompt = systemPrompt;
            this.userPrompt = userPrompt;
            if (failure != null) {
                throw failure;
            }
            return answer;
        }
    }
}
