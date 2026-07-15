package com.example.disk.storage;

import com.example.disk.common.BusinessException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.*;

/**
 * 本地文件存储服务实现
 * 使用本地文件系统模拟MinIO对象存储
 */
@Slf4j
@Service
public class LocalFileStorageServiceImpl implements FileStorageService {

    @Value("${file.storage.base-path}")
    private String basePath;

    @Value("${file.storage.chunk-path}")
    private String chunkPath;

    private Path baseDir;
    private Path chunkDir;

    @PostConstruct
    public void init() {
        try {
            baseDir = Paths.get(basePath).toAbsolutePath().normalize();
            chunkDir = Paths.get(chunkPath).toAbsolutePath().normalize();

            Files.createDirectories(baseDir);
            Files.createDirectories(chunkDir);

            log.info("文件存储目录: {}", baseDir);
            log.info("分片存储目录: {}", chunkDir);
        } catch (IOException e) {
            log.error("初始化文件存储目录失败", e);
            throw new RuntimeException("初始化文件存储目录失败", e);
        }
    }

    @Override
    public String upload(Long userId, MultipartFile file, String filePath) throws IOException {
        Path targetPath = resolvePath(userId, filePath);
        Files.createDirectories(targetPath.getParent());

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }

        log.info("文件上传成功: userId={}, path={}, size={}", userId, filePath, file.getSize());
        return filePath;
    }

    @Override
    public String upload(Long userId, InputStream inputStream, String filePath, String contentType) throws IOException {
        Path targetPath = resolvePath(userId, filePath);
        Files.createDirectories(targetPath.getParent());

        Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);

        log.info("文件上传成功: userId={}, path={}", userId, filePath);
        return filePath;
    }

    @Override
    public InputStream download(String filePath) throws IOException {
        Path targetPath = baseDir.resolve(filePath).normalize();

        if (!targetPath.startsWith(baseDir)) {
            throw new BusinessException("非法的文件路径");
        }

        if (!Files.exists(targetPath)) {
            throw new BusinessException("文件不存在");
        }

        return Files.newInputStream(targetPath);
    }

    @Override
    public boolean delete(String filePath) {
        try {
            Path targetPath = baseDir.resolve(filePath).normalize();

            if (!targetPath.startsWith(baseDir)) {
                return false;
            }

            boolean deleted = Files.deleteIfExists(targetPath);
            if (deleted) {
                log.info("文件删除成功: path={}", filePath);
            }
            return deleted;
        } catch (IOException e) {
            log.error("删除文件失败: path={}", filePath, e);
            return false;
        }
    }

    @Override
    public boolean exists(String filePath) {
        try {
            Path targetPath = baseDir.resolve(filePath).normalize();
            if (!targetPath.startsWith(baseDir)) {
                return false;
            }
            return Files.exists(targetPath);
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public long getFileSize(String filePath) {
        try {
            Path targetPath = baseDir.resolve(filePath).normalize();
            if (!targetPath.startsWith(baseDir)) {
                return 0;
            }
            return Files.size(targetPath);
        } catch (IOException e) {
            return 0;
        }
    }

    @Override
    public String uploadChunk(Long userId, MultipartFile file, String uploadId, int chunkIndex) throws IOException {
        Path userChunkDir = chunkDir.resolve(String.valueOf(userId)).resolve(uploadId);
        Files.createDirectories(userChunkDir);

        Path chunkFilePath = userChunkDir.resolve(String.valueOf(chunkIndex));

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, chunkFilePath, StandardCopyOption.REPLACE_EXISTING);
        }

        log.debug("分片上传成功: userId={}, uploadId={}, chunkIndex={}", userId, uploadId, chunkIndex);
        return chunkFilePath.toString();
    }

    @Override
    public String mergeChunks(Long userId, String uploadId, int totalChunks, String targetPath) throws IOException {
        Path userChunkDir = chunkDir.resolve(String.valueOf(userId)).resolve(uploadId);
        Path targetFilePath = resolvePath(userId, targetPath);
        Files.createDirectories(targetFilePath.getParent());

        // 合并所有分片
        try (OutputStream outputStream = new BufferedOutputStream(Files.newOutputStream(targetFilePath))) {
            for (int i = 0; i < totalChunks; i++) {
                Path chunkFilePath = userChunkDir.resolve(String.valueOf(i));
                if (!Files.exists(chunkFilePath)) {
                    throw new BusinessException("分片 " + i + " 不存在，合并失败");
                }

                try (InputStream inputStream = new BufferedInputStream(Files.newInputStream(chunkFilePath))) {
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        outputStream.write(buffer, 0, bytesRead);
                    }
                }
            }
        }

        // 合并成功后清理分片
        cleanChunks(userId, uploadId);

        log.info("分片合并成功: userId={}, uploadId={}, totalChunks={}, targetPath={}",
                userId, uploadId, totalChunks, targetPath);

        return targetPath;
    }

    @Override
    public boolean chunkExists(Long userId, String uploadId, int chunkIndex) {
        Path chunkFilePath = chunkDir.resolve(String.valueOf(userId))
                .resolve(uploadId)
                .resolve(String.valueOf(chunkIndex));
        return Files.exists(chunkFilePath);
    }

    @Override
    public void cleanChunks(Long userId, String uploadId) {
        try {
            Path userChunkDir = chunkDir.resolve(String.valueOf(userId)).resolve(uploadId);
            if (Files.exists(userChunkDir)) {
                // 删除分片目录及其所有内容
                Files.walk(userChunkDir)
                        .sorted((a, b) -> -a.compareTo(b)) // 逆序，先删文件再删目录
                        .forEach(path -> {
                            try {
                                Files.delete(path);
                            } catch (IOException e) {
                                log.warn("删除分片文件失败: {}", path, e);
                            }
                        });
                log.debug("分片清理完成: userId={}, uploadId={}", userId, uploadId);
            }
        } catch (IOException e) {
            log.warn("清理分片失败: userId={}, uploadId={}", userId, uploadId, e);
        }
    }

    /**
     * 解析文件路径，确保路径安全
     *
     * @param userId   用户ID
     * @param filePath 相对路径
     * @return 绝对路径
     */
    private Path resolvePath(Long userId, String filePath) {
        // 文件按用户分目录存储
        String userPath = "user_" + userId + "/" + filePath;
        Path resolvedPath = baseDir.resolve(userPath).normalize();

        // 安全检查，防止路径遍历攻击
        if (!resolvedPath.startsWith(baseDir)) {
            throw new BusinessException("非法的文件路径");
        }

        return resolvedPath;
    }
}
