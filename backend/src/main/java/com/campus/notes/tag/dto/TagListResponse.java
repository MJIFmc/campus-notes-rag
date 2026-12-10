/**
 * 文件作用：标签列表接口的响应体，把标签集合统一包装成一个 items 字段返回给前端
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 以 record 定义不可变响应结构，仅含 List<TagResponse> items 一个字段。
 * 2. Controller 查询到标签列表后直接 new TagListResponse(...) 包装，再由 ApiResponse.ok 统一信封返回。
 * 3. 采用列表对象而非裸数组的包装形式，便于后续在不破坏接口契约的前提下扩展分页等字段。
 */
package com.campus.notes.tag.dto;

import java.util.List;

public record TagListResponse(List<TagResponse> items) {
}
