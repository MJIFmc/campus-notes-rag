/**
 * 文件作用：定义文本向量化的统一抽象，屏蔽底层 embedding 服务实现，供索引构建与语义检索复用。
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. 声明唯一的 embed(List<String>) 方法，批量输入文本、按顺序返回等长的 float 向量列表。
 * 2. 由 OllamaEmbeddingClient 提供远程实现，NoteIndexService 建索引与 RagSearchService 查词时注入调用。
 * 3. 接口本身不做实现，只约束“一次调用返回与输入一一对应的向量”这一契约。
 */
package com.campus.notes.rag;

import java.util.List;

public interface EmbeddingClient {

    List<float[]> embed(List<String> inputs);
}
