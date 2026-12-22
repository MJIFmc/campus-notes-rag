/**
 * 文件作用：资料列表拖动排序接口的请求体，按目标展示顺序提交当前用户的全部资料 ID。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. fileIds 必填，元素不能为 null；顺序即目标顺序（第一个排在最前）。
 * 2. 重复项、越权 ID、缺失 ID 由 FileStorageService 统一校验并拒绝，避免只重排部分数据。
 */
package com.campus.notes.file.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record FileOrderRequest(
        @NotEmpty(message = "文件顺序不能为空")
        List<@NotNull(message = "文件 ID 不能为空") Long> fileIds) {
}
