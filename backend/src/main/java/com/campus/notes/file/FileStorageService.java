/**
 * 文件作用：实现文件上传、列表、下载、删除的核心业务，并同时维护磁盘文件与 file_asset 元数据。
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. list 按 userId 过滤并按 createdAt 倒序查询，转成 FileResponse 列表返回，保证用户只能看到自己的文件。
 * 2. upload 依次校验空文件、单文件大小、扩展名白名单（大小写归一），再用 UUID 生成 storedName；随后 enforceUserQuota 校验文件数与总容量，Files.copy 不带 REPLACE_EXISTING 以“仅新建”方式落盘防止跟随符号链接，落盘或 insert 失败时 cleanupFailedUpload 清理残留文件。
 * 3. download/delete 均先经 requireOwnedFile 以 fileId+userId 双条件查询，不存在即抛 RESOURCE_NOT_FOUND，实现越权访问与用户隔离；删除时先删磁盘文件再按双条件删记录，文件缺失时仍继续清理元数据。
 * 4. 所有路径都经 storageRoot/userDirectory/storedPath/realTarget 做 toAbsolutePath+normalize+startsWith 校验并拒绝符号链接，防止目录穿越逃逸上传根目录。
 * 5. 磁盘 IOException 统一包装为 BusinessException(INTERNAL_ERROR) 抛出，并在清理失败时用 addSuppressed 保留原始异常链，避免静默降级。
 */
package com.campus.notes.file;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.file.dto.FileDeleteResponse;
import com.campus.notes.file.dto.FileDownload;
import com.campus.notes.file.dto.FileResponse;

@Service
public class FileStorageService {

    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

    private final FileAssetMapper fileAssetMapper;
    private final FileStorageProperties properties;

    public FileStorageService(FileAssetMapper fileAssetMapper, FileStorageProperties properties) {
        this.fileAssetMapper = fileAssetMapper;
        this.properties = properties;
    }

    public List<FileResponse> list(Long userId) {
        return fileAssetMapper.selectList(
                        Wrappers.<FileAsset>lambdaQuery()
                                .eq(FileAsset::getUserId, userId)
                                .orderByDesc(FileAsset::getCreatedAt))
                .stream()
                .map(FileStorageService::toResponse)
                .toList();
    }

    public FileResponse upload(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "文件不能为空");
        }
        if (file.getSize() > properties.getMaxSizeBytes()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "文件大小超过限制");
        }

        String originalName = baseName(file.getOriginalFilename());
        String extension = extensionOf(originalName);
        Set<String> allowedExtensions = properties.getAllowedExtensions().stream()
                .filter(Objects::nonNull)
                .map(value -> value.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        if (!allowedExtensions.contains(extension)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "不支持的文件类型");
        }

        String storedName = UUID.randomUUID() + "." + extension;
        Path uploadRoot = storageRoot();
        Path userDirectory = userDirectory(uploadRoot, userId);
        Path target = storedPath(userDirectory, storedName);
        enforceUserQuota(userId, file.getSize());
        try (InputStream input = file.getInputStream()) {
            // Without REPLACE_EXISTING this is a create-new copy and will not follow an
            // existing target, including a symbolic link.
            Files.copy(input, target);
        } catch (FileAlreadyExistsException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件保存失败");
        } catch (IOException e) {
            cleanupFailedUpload(target, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件保存失败");
        }

        FileAsset asset = new FileAsset();
        asset.setUserId(userId);
        asset.setOriginalName(originalName);
        asset.setStoredName(storedName);
        asset.setContentType(contentType(file.getContentType()));
        asset.setSizeBytes(file.getSize());
        asset.setCreatedAt(LocalDateTime.now());
        try {
            fileAssetMapper.insert(asset);
        } catch (RuntimeException e) {
            cleanupFailedUpload(target, e);
            throw e;
        }
        return toResponse(asset);
    }

    public FileDownload download(Long userId, Long fileId) {
        FileAsset asset = requireOwnedFile(userId, fileId);
        Path uploadRoot = storageRoot();
        Path userDirectory = userDirectory(uploadRoot, userId);
        Path target = storedPath(userDirectory, asset.getStoredName());
        Path realTarget = realTarget(uploadRoot, userDirectory, target);
        if (!Files.isRegularFile(realTarget, LinkOption.NOFOLLOW_LINKS)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        try {
            return new FileDownload(
                    new FileSystemResource(realTarget),
                    asset.getOriginalName(),
                    contentType(asset.getContentType()),
                    Files.size(realTarget));
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件读取失败");
        }
    }

    public FileDeleteResponse delete(Long userId, Long fileId) {
        FileAsset asset = requireOwnedFile(userId, fileId);
        Path uploadRoot = storageRoot();
        Path userDirectory = userDirectory(uploadRoot, userId);
        Path target = storedPath(userDirectory, asset.getStoredName());
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            Path realTarget = realTarget(uploadRoot, userDirectory, target);
            if (!Files.isRegularFile(realTarget, LinkOption.NOFOLLOW_LINKS)) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
            }
            try {
                Files.delete(realTarget);
            } catch (IOException e) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件删除失败");
            }
        }
        fileAssetMapper.delete(Wrappers.<FileAsset>lambdaQuery()
                .eq(FileAsset::getFileId, fileId)
                .eq(FileAsset::getUserId, userId));
        return new FileDeleteResponse(true);
    }

    private void enforceUserQuota(Long userId, long newSizeBytes) {
        List<FileAsset> assets = fileAssetMapper.selectList(
                Wrappers.<FileAsset>lambdaQuery().eq(FileAsset::getUserId, userId));
        if (assets == null) {
            assets = List.of();
        }
        if (assets.size() >= properties.getMaxFileCount()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    "文件数量已达上限（最多 " + properties.getMaxFileCount() + " 个）");
        }
        long totalBytes = 0;
        for (FileAsset asset : assets) {
            if (asset != null && asset.getSizeBytes() != null) {
                totalBytes += asset.getSizeBytes();
            }
        }
        if (newSizeBytes > properties.getMaxTotalBytes() - totalBytes) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    "存储空间已达上限（最多 " + properties.getMaxTotalBytes() + " 字节）");
        }
    }

    private FileAsset requireOwnedFile(Long userId, Long fileId) {
        FileAsset asset = fileAssetMapper.selectOne(
                Wrappers.<FileAsset>lambdaQuery()
                        .eq(FileAsset::getFileId, fileId)
                        .eq(FileAsset::getUserId, userId));
        if (asset == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        return asset;
    }

    private Path storageRoot() {
        try {
            Path configuredRoot = properties.getUploadDir().toAbsolutePath().normalize();
            Files.createDirectories(configuredRoot);
            return configuredRoot.toRealPath();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件存储不可用");
        }
    }

    private Path userDirectory(Path uploadRoot, Long userId) {
        Path directory = uploadRoot.resolve(String.valueOf(userId)).normalize();
        if (directory.equals(uploadRoot)
                || !directory.startsWith(uploadRoot)
                || Files.isSymbolicLink(directory)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        try {
            Files.createDirectories(directory);
            if (Files.isSymbolicLink(directory)) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
            }
            Path realDirectory = directory.toRealPath();
            if (realDirectory.equals(uploadRoot) || !realDirectory.startsWith(uploadRoot)) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
            }
            return realDirectory;
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件存储不可用");
        }
    }

    private Path storedPath(Path userDirectory, String storedName) {
        Path target = userDirectory.resolve(storedName).normalize();
        if (target.equals(userDirectory) || !target.startsWith(userDirectory)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        return target;
    }

    private Path realTarget(Path uploadRoot, Path userDirectory, Path target) {
        if (Files.isSymbolicLink(target)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        try {
            Path realTarget = target.toRealPath();
            if (!realTarget.startsWith(uploadRoot) || !realTarget.startsWith(userDirectory)) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
            }
            return realTarget;
        } catch (NoSuchFileException e) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件读取失败");
        }
    }

    private static void cleanupFailedUpload(Path target, Exception failure) {
        try {
            Files.deleteIfExists(target);
        } catch (IOException cleanupException) {
            failure.addSuppressed(cleanupException);
        }
    }

    private static String baseName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "文件名不能为空");
        }
        String normalized = originalName.replace('\\', '/');
        String baseName = normalized.substring(normalized.lastIndexOf('/') + 1);
        if (baseName.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "文件名不能为空");
        }
        return baseName;
    }

    private static String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String contentType(String contentType) {
        return contentType == null || contentType.isBlank()
                ? DEFAULT_CONTENT_TYPE
                : contentType;
    }

    private static FileResponse toResponse(FileAsset asset) {
        return new FileResponse(
                asset.getFileId(),
                asset.getOriginalName(),
                asset.getContentType(),
                asset.getSizeBytes(),
                asset.getCreatedAt());
    }
}
