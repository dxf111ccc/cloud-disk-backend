package com.example.disk.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

/**
 * 文件存储服务接口
 * 模拟MinIO对象存储，使用本地文件系统实现
 */
public interface FileStorageService {

    /**
     * 上传文件
     *
     * @param userId   用户ID
     * @param file     上传的文件
     * @param filePath 存储路径（相对路径）
     * @return 文件存储路径
     * @throws IOException IO异常
     */
    String upload(Long userId, MultipartFile file, String filePath) throws IOException;

    /**
     * 上传文件（从输入流）
     *
     * @param userId      用户ID
     * @param inputStream 输入流
     * @param filePath    存储路径（相对路径）
     * @param contentType 文件类型
     * @return 文件存储路径
     * @throws IOException IO异常
     */
    String upload(Long userId, InputStream inputStream, String filePath, String contentType) throws IOException;

    /**
     * 下载文件
     *
     * @param filePath 文件路径
     * @return 文件输入流
     * @throws IOException IO异常
     */
    InputStream download(String filePath) throws IOException;

    /**
     * 删除文件
     *
     * @param filePath 文件路径
     * @return 是否删除成功
     */
    boolean delete(String filePath);

    /**
     * 判断文件是否存在
     *
     * @param filePath 文件路径
     * @return 是否存在
     */
    boolean exists(String filePath);

    /**
     * 获取文件大小
     *
     * @param filePath 文件路径
     * @return 文件大小（字节）
     */
    long getFileSize(String filePath);

    /**
     * 上传分片
     *
     * @param userId    用户ID
     * @param file      分片文件
     * @param uploadId  上传任务ID
     * @param chunkIndex 分片索引
     * @return 分片存储路径
     * @throws IOException IO异常
     */
    String uploadChunk(Long userId, MultipartFile file, String uploadId, int chunkIndex) throws IOException;

    /**
     * 合并分片
     *
     * @param userId      用户ID
     * @param uploadId    上传任务ID
     * @param totalChunks 总分片数
     * @param targetPath  目标文件路径
     * @return 合并后的文件路径
     * @throws IOException IO异常
     */
    String mergeChunks(Long userId, String uploadId, int totalChunks, String targetPath) throws IOException;

    /**
     * 检查分片是否已上传
     *
     * @param userId     用户ID
     * @param uploadId   上传任务ID
     * @param chunkIndex 分片索引
     * @return 是否已上传
     */
    boolean chunkExists(Long userId, String uploadId, int chunkIndex);

    /**
     * 清理分片文件
     *
     * @param userId   用户ID
     * @param uploadId 上传任务ID
     */
    void cleanChunks(Long userId, String uploadId);
}
