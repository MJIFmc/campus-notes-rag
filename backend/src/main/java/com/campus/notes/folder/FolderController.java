/**
 * 文件作用：暴露 /api/folders 下的文件夹查询与创建 REST 接口，把 HTTP 请求转交给 FolderService 并统一包装成 ApiResponse。
 * 所属层次：接口层（Controller）
 * 代码逻辑：
 * 1. 类上 @RestController + @RequestMapping("/api/folders") 声明 JSON 返回与统一路由前缀，构造器注入 FolderService。
 * 2. GET 接口 list 调用 folderService.list(userId)，结果再包成 FolderListResponse 后由 ApiResponse.ok 返回。
 * 3. POST 接口 create 用 @Valid @RequestBody 触发记录类上的 Bean Validation 校验，创建成功后返回 201 CREATED 状态码。
 * 4. 两个接口都通过 @AuthenticationPrincipal AuthUser 取出当前登录用户，currentUserId 在 authUser 为 null 时抛 UNAUTHORIZED，避免越权访问他人数据。
 */
package com.campus.notes.folder;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campus.notes.auth.AuthUser;
import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.folder.dto.CreateFolderRequest;
import com.campus.notes.folder.dto.FolderListResponse;
import com.campus.notes.folder.dto.FolderResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/folders")
public class FolderController {

    private final FolderService folderService;

    public FolderController(FolderService folderService) {
        this.folderService = folderService;
    }

    @GetMapping
    public ApiResponse<FolderListResponse> list(@AuthenticationPrincipal AuthUser authUser) {
        return ApiResponse.ok(new FolderListResponse(folderService.list(currentUserId(authUser))));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FolderResponse>> create(
            @AuthenticationPrincipal AuthUser authUser,
            @Valid @RequestBody CreateFolderRequest request) {
        FolderResponse folder = folderService.create(currentUserId(authUser), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(folder));
    }

    private static Long currentUserId(AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return authUser.userId();
    }
}
