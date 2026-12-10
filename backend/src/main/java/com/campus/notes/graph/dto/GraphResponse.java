/**
 * 文件作用：把知识图谱的节点列表与边列表聚合为一个响应体，作为 GET /api/graph 的返回数据结构。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. record 只声明 nodes 与 edges 两个集合字段，由编译器生成构造器与访问器，不含业务逻辑。
 * 2. 节点与边均由 GraphService 组装，未命中笔记时使用 List.of() 返回两个空集合，前端无需判空。
 * 3. 作为 GraphController 中 ApiResponse 的泛型载荷，保持接口返回结构统一。
 */
package com.campus.notes.graph.dto;

import java.util.List;

public record GraphResponse(List<GraphNodeResponse> nodes, List<GraphEdgeResponse> edges) {
}
