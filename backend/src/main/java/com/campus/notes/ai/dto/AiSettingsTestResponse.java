/**
 * 文件作用：AI 连接测试成功的响应体。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 仅返回 ok=true；失败时抛 BusinessException 并由全局异常处理器返回统一错误结构。
 * 2. 不返回任何模型回答、地址或密钥信息，避免测试接口变成回显通道。
 */
package com.campus.notes.ai.dto;

public record AiSettingsTestResponse(boolean ok) {
}
