/**
 * 文件作用：提供笔记知识图谱的 HTTP 查询入口，把当前登录用户可见的图谱数据返回给前端。
 * 所属层次：接口层（Controller）
 * 代码逻辑：
 * 1. 通过构造器注入 GraphService，控制器本身不处理业务，只做参数校验与响应包装。
 * 2. 暴露 GET /api/graph，用 @AuthenticationPrincipal 取出 AuthUser，再调用 graphService.getGraph(authUser.userId())。
 * 3. 认证对象为空时直接抛 BusinessException(ErrorCode.UNAUTHORIZED)，不继续往下调用业务层。
 * 4. 结果统一用 ApiResponse.ok 包装，保证响应结构与其它接口一致。
 */
package com.campus.notes.graph;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campus.notes.auth.AuthUser;
import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.graph.dto.GraphResponse;

@RestController
@RequestMapping("/api/graph")
public class GraphController {

    private final GraphService graphService;

    public GraphController(GraphService graphService) {
        this.graphService = graphService;
    }

    @GetMapping
    public ApiResponse<GraphResponse> get(@AuthenticationPrincipal AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return ApiResponse.ok(graphService.getGraph(authUser.userId()));
    }
}
