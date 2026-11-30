package com.campus.notes.file;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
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
        Path target = storedPath(userId, storedName);
        try {
            Files.createDirectories(target.getParent());
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, target);
            }
        } catch (IOException e) {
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
            try {
                Files.deleteIfExists(target);
            } catch (IOException cleanupException) {
                e.addSuppressed(cleanupException);
            }
            throw e;
        }
        return toResponse(asset);
    }

    public FileDownload download(Long userId, Long fileId) {
        FileAsset asset = requireOwnedFile(userId, fileId);
        Path path = storedPath(userId, asset.getStoredName());
        if (!Files.isRegularFile(path)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        try {
            return new FileDownload(
                    new FileSystemResource(path),
                    asset.getOriginalName(),
                    contentType(asset.getContentType()),
                    Files.size(path));
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件读取失败");
        }
    }

    public FileDeleteResponse delete(Long userId, Long fileId) {
        FileAsset asset = requireOwnedFile(userId, fileId);
        Path path = storedPath(userId, asset.getStoredName());
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件删除失败");
        }
        fileAssetMapper.delete(Wrappers.<FileAsset>lambdaQuery()
                .eq(FileAsset::getFileId, fileId)
                .eq(FileAsset::getUserId, userId));
        return new FileDeleteResponse(true);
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

    private Path storedPath(Long userId, String storedName) {
        Path uploadRoot = properties.getUploadDir().toAbsolutePath().normalize();
        Path userDirectory = uploadRoot.resolve(String.valueOf(userId)).normalize();
        Path target = userDirectory.resolve(storedName).normalize();
        if (userDirectory.equals(uploadRoot)
                || !userDirectory.startsWith(uploadRoot)
                || target.equals(userDirectory)
                || !target.startsWith(userDirectory)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        return target;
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
