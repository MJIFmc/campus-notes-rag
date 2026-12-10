/**
 * 文件作用：定义「更新笔记」接口的请求体，在新建字段基础上增加版本号以支持乐观锁并发控制。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 由 Spring MVC 反序列化并触发 Jakarta Validation 校验，校验失败在进入业务层前即被拦截。
 * 2. title 标注 @NotBlank 且 @Size(max = 200)，contentMd 限制 @Size(max = 100000) 与标题共同约束入参规模。
 * 3. folderId 用 @JsonSerialize(ToStringSerializer) 处理 Long 精度；tagIds 最多 20 个，控制关联重写成本。
 * 4. version 标注 @NotNull @Min(1)，Service 层据此比对当前版本，版本不一致则拒绝更新以防覆盖他人修改。
 * 5. 写操作归属校验（笔记是否属于当前用户）不在 DTO 完成，交由 Service 结合登录上下文判断。
 */
package com.campus.notes.note.dto;

import java.util.List;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateNoteRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 100000) String contentMd,
        @JsonSerialize(using = ToStringSerializer.class) Long folderId,
        @Size(max = 20) List<Long> tagIds,
        @NotNull @Min(1) Integer version) {
}
