/**
 * 文件作用：创建标签接口的请求体，承载客户端提交的标签名称并承担请求参数校验
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 以 Java record 定义不可变请求体，只有 name 一个字段，供 Controller 的 @Valid @RequestBody 反序列化绑定。
 * 2. name 上使用 @NotBlank 禁止空白值、@Size(max = 50) 限制最大长度，与业务层 MAX_NAME_LENGTH 保持一致，在参数绑定阶段即拦截非法输入。
 * 3. 业务层进一步 trim 并做空值/长度兜底校验，本对象本身不包含行为逻辑。
 */
package com.campus.notes.tag.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTagRequest(@NotBlank @Size(max = 50) String name) {
}
