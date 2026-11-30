package com.campus.notes.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.file.dto.FileDeleteResponse;
import com.campus.notes.file.dto.FileDownload;
import com.campus.notes.file.dto.FileResponse;

@ExtendWith(MockitoExtension.class)
class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    @Mock
    FileAssetMapper fileAssetMapper;

    private FileStorageProperties properties;
    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        properties = new FileStorageProperties();
        properties.setUploadDir(tempDir);
        fileStorageService = new FileStorageService(fileAssetMapper, properties);
    }

    @Test
    void uploadWritesUuidFileUnderUserDirectory() throws Exception {
        when(fileAssetMapper.insert(any(FileAsset.class))).thenAnswer(invocation -> {
            FileAsset asset = invocation.getArgument(0);
            asset.setFileId(12L);
            return 1;
        });
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.MD", "text/markdown", "hello".getBytes(StandardCharsets.UTF_8));

        FileResponse response = fileStorageService.upload(9L, file);

        ArgumentCaptor<FileAsset> captor = ArgumentCaptor.forClass(FileAsset.class);
        verify(fileAssetMapper).insert(captor.capture());
        FileAsset asset = captor.getValue();
        Path stored = tempDir.resolve("9").resolve(asset.getStoredName());
        assertThat(response.fileId()).isEqualTo(12L);
        assertThat(response.name()).isEqualTo("notes.MD");
        assertThat(response.size()).isEqualTo(5L);
        assertThat(response.createdAt()).isNotNull();
        assertThat(asset.getStoredName()).endsWith(".md");
        UUID.fromString(asset.getStoredName().substring(0, asset.getStoredName().length() - 3));
        assertThat(stored).exists();
        assertThat(Files.readString(stored)).isEqualTo("hello");
    }

    @Test
    void uploadRejectsInvalidExtension() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "run.exe", "application/octet-stream", new byte[] {1});

        assertThatThrownBy(() -> fileStorageService.upload(9L, file))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));

        verifyNoInteractions(fileAssetMapper);
        assertThat(tempDir.resolve("9")).doesNotExist();
    }

    @Test
    void uploadRejectsOversizedFile() {
        properties.setMaxSizeBytes(4);
        MockMultipartFile file = new MockMultipartFile(
                "file", "large.txt", "text/plain", new byte[5]);

        assertThatThrownBy(() -> fileStorageService.upload(9L, file))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));

        verifyNoInteractions(fileAssetMapper);
        assertThat(tempDir.resolve("9")).doesNotExist();
    }

    @Test
    void uploadRejectsWhenUserFileCountReached() {
        properties.setMaxFileCount(1);
        when(fileAssetMapper.selectList(any())).thenReturn(List.of(asset("existing.txt")));
        MockMultipartFile file = new MockMultipartFile(
                "file", "new.txt", "text/plain", new byte[] {1});

        assertThatThrownBy(() -> fileStorageService.upload(9L, file))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID);
                    assertThat(e.getMessage()).contains("文件数量");
                });

        verify(fileAssetMapper, never()).insert(any(FileAsset.class));
    }

    @Test
    void uploadRejectsWhenUserTotalBytesWouldExceedQuota() {
        properties.setMaxTotalBytes(10);
        when(fileAssetMapper.selectList(any())).thenReturn(List.of(asset("existing.txt")));
        MockMultipartFile file = new MockMultipartFile(
                "file", "new.txt", "text/plain", new byte[5]);

        assertThatThrownBy(() -> fileStorageService.upload(9L, file))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID);
                    assertThat(e.getMessage()).contains("存储空间");
                });

        verify(fileAssetMapper, never()).insert(any(FileAsset.class));
    }

    @Test
    void uploadRejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);

        assertThatThrownBy(() -> fileStorageService.upload(9L, file))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));

        verifyNoInteractions(fileAssetMapper);
    }

    @Test
    void uploadUsesOnlyBasenameOfPathLikeOriginalName() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "..\\..\\private\\safe.txt", "text/plain", new byte[] {1});

        fileStorageService.upload(9L, file);

        ArgumentCaptor<FileAsset> captor = ArgumentCaptor.forClass(FileAsset.class);
        verify(fileAssetMapper).insert(captor.capture());
        assertThat(captor.getValue().getOriginalName()).isEqualTo("safe.txt");
        assertThat(tempDir.resolve("9").resolve(captor.getValue().getStoredName())).exists();
        assertThat(tempDir.resolve("safe.txt")).doesNotExist();
    }

    @Test
    void databaseFailureDeletesUploadedFile() {
        when(fileAssetMapper.insert(any(FileAsset.class)))
                .thenThrow(new DuplicateKeyException("duplicate"));
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", new byte[] {1});

        assertThatThrownBy(() -> fileStorageService.upload(9L, file))
                .isInstanceOf(DuplicateKeyException.class);

        ArgumentCaptor<FileAsset> captor = ArgumentCaptor.forClass(FileAsset.class);
        verify(fileAssetMapper).insert(captor.capture());
        assertThat(tempDir.resolve("9").resolve(captor.getValue().getStoredName())).doesNotExist();
    }

    @Test
    void downloadReturnsOwnedFile() throws Exception {
        Path userDirectory = Files.createDirectories(tempDir.resolve("9"));
        Files.writeString(userDirectory.resolve("stored.txt"), "content");
        when(fileAssetMapper.selectOne(any())).thenReturn(asset("stored.txt"));

        FileDownload download = fileStorageService.download(9L, 12L);

        assertThat(download.originalName()).isEqualTo("notes.txt");
        assertThat(download.contentType()).isEqualTo("text/plain");
        assertThat(download.contentLength()).isEqualTo(7L);
        assertThat(download.resource().getInputStream().readAllBytes())
                .isEqualTo("content".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void downloadRejectsPathOutsideUserDirectory() {
        when(fileAssetMapper.selectOne(any())).thenReturn(asset("../../outside.txt"));

        assertThatThrownBy(() -> fileStorageService.download(9L, 12L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND));
    }

    @Test
    void missingOrForeignDownloadAndDeleteReturnNotFound() {
        when(fileAssetMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> fileStorageService.download(9L, 99L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND));
        assertThatThrownBy(() -> fileStorageService.delete(9L, 99L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND));

        verify(fileAssetMapper, never()).delete(any());
    }

    @Test
    void deleteRemovesFileAndMetadata() throws Exception {
        Path userDirectory = Files.createDirectories(tempDir.resolve("9"));
        Path stored = Files.writeString(userDirectory.resolve("stored.txt"), "content");
        when(fileAssetMapper.selectOne(any())).thenReturn(asset("stored.txt"));

        FileDeleteResponse response = fileStorageService.delete(9L, 12L);

        assertThat(response.deleted()).isTrue();
        assertThat(stored).doesNotExist();
        verify(fileAssetMapper).delete(any());
    }

    @Test
    void deleteRemovesMetadataWhenPhysicalFileIsMissing() {
        when(fileAssetMapper.selectOne(any())).thenReturn(asset("missing.txt"));

        FileDeleteResponse response = fileStorageService.delete(9L, 12L);

        assertThat(response.deleted()).isTrue();
        verify(fileAssetMapper).delete(any());
    }

    @Test
    void failedCopyDeletesPartialFile() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(2L);
        when(file.getOriginalFilename()).thenReturn("broken.txt");
        InputStream brokenInput = new InputStream() {
            private boolean firstRead = true;

            @Override
            public int read(byte[] bytes, int offset, int length) throws IOException {
                if (firstRead) {
                    firstRead = false;
                    bytes[offset] = 'x';
                    return 1;
                }
                throw new IOException("read failed");
            }

            @Override
            public int read() {
                return 'x';
            }
        };
        when(file.getInputStream()).thenReturn(brokenInput);

        assertThatThrownBy(() -> fileStorageService.upload(9L, file))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INTERNAL_ERROR));

        try (var paths = Files.list(tempDir.resolve("9"))) {
            assertThat(paths.toList()).isEmpty();
        }
        verify(fileAssetMapper, never()).insert(any(FileAsset.class));
    }

    @Test
    void uploadRejectsSymlinkedUserDirectory() throws Exception {
        Path uploadRoot = Files.createDirectories(tempDir.resolve("uploads"));
        Path outside = Files.createDirectories(tempDir.resolve("outside"));
        properties.setUploadDir(uploadRoot);
        createSymlinkOrAbort(uploadRoot.resolve("9"), outside);
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", new byte[] {1});

        assertThatThrownBy(() -> fileStorageService.upload(9L, file))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND));

        verifyNoInteractions(fileAssetMapper);
        try (var paths = Files.list(outside)) {
            assertThat(paths.toList()).isEmpty();
        }
    }

    @Test
    void downloadAndDeleteRejectSymlinkedTarget() throws Exception {
        Path uploadRoot = Files.createDirectories(tempDir.resolve("uploads"));
        Path userDirectory = Files.createDirectories(uploadRoot.resolve("9"));
        Path outside = Files.writeString(tempDir.resolve("outside.txt"), "secret");
        properties.setUploadDir(uploadRoot);
        createSymlinkOrAbort(userDirectory.resolve("stored.txt"), outside);
        when(fileAssetMapper.selectOne(any())).thenReturn(asset("stored.txt"));

        assertThatThrownBy(() -> fileStorageService.download(9L, 12L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND));
        assertThatThrownBy(() -> fileStorageService.delete(9L, 12L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND));

        assertThat(Files.readString(outside)).isEqualTo("secret");
        assertThat(userDirectory.resolve("stored.txt")).isSymbolicLink();
        verify(fileAssetMapper, never()).delete(any());
    }

    private static void createSymlinkOrAbort(Path link, Path target) {
        try {
            Files.createSymbolicLink(link, target);
        } catch (UnsupportedOperationException | IOException | SecurityException e) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported: " + e.getMessage());
        }
    }

    private static FileAsset asset(String storedName) {
        FileAsset asset = new FileAsset();
        asset.setFileId(12L);
        asset.setUserId(9L);
        asset.setOriginalName("notes.txt");
        asset.setStoredName(storedName);
        asset.setContentType("text/plain");
        asset.setSizeBytes(7L);
        asset.setCreatedAt(LocalDateTime.now());
        return asset;
    }
}
