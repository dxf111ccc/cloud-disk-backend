package com.example.disk.service;

import com.example.disk.entity.DiskFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * 文件服务接口
 */
public interface FileService {

    /**
     * 创建文件夹
     *
     * @param userId   用户ID
     * @param parentId 父目录ID
     * @param name     文件夹名称
     * @return 创建的文件夹信息
     */
    DiskFile createFolder(Long userId, Long parentId, String name);

    /**
     * 获取指定目录下的文件列表
     *
     * @param userId   用户ID
     * @param parentId 父目录ID
     * @return 文件列表
     */
    List<DiskFile> listFiles(Long userId, Long parentId);

    /**
     * 根据ID获取文件信息
     *
     * @param userId 用户ID
     * @param fileId 文件ID
     * @return 文件信息
     */
    DiskFile getFileById(Long userId, Long fileId);

    /**
     * 上传文件（单文件）
     *
     * @param userId   用户ID
     * @param parentId 父目录ID
     * @param file     上传的文件
     * @return 文件信息
     * @throws IOException IO异常
     */
    DiskFile uploadFile(Long userId, Long parentId, MultipartFile file) throws IOException;

    /**
     * 上传文件分片
     *
     * @param userId     用户ID
     * @param uploadId   上传任务ID
     * @param chunkIndex 分片索引
     * @param file       分片文件
     * @return 分片上传结果
     * @throws IOException IO异常
     */
    Map<String, Object> uploadChunk(Long userId, String uploadId, int chunkIndex, MultipartFile file) throws IOException;

    /**
     * 合并分片并创建文件记录
     *
     * @param userId      用户ID
     * @param parentId    父目录ID
     * @param uploadId    上传任务ID
     * @param filename    文件名
     * @param totalChunks 总分片数
     * @param totalSize   总大小
     * @return 文件信息
     * @throws IOException IO异常
     */
    DiskFile mergeChunks(Long userId, Long parentId, String uploadId, String filename,
                         int totalChunks, long totalSize) throws IOException;

    /**
     * 检查分片是否已上传（秒传功能）
     *
     * @param userId     用户ID
     * @param uploadId   上传任务ID
     * @param chunkIndex 分片索引
     * @return 是否已上传
     */
    boolean checkChunk(Long userId, String uploadId, int chunkIndex);

    /**
     * 删除文件/文件夹
     *
     * @param userId 用户ID
     * @param fileId 文件ID
     * @return 是否删除成功
     */
    boolean deleteFile(Long userId, Long fileId);

    /**
     * 重命名文件/文件夹
     *
     * @param userId 用户ID
     * @param fileId 文件ID
     * @param newName 新名称
     * @return 更新后的文件信息
     */
    DiskFile renameFile(Long userId, Long fileId, String newName);

    /**
     * 移动文件/文件夹
     *
     * @param userId     用户ID
     * @param fileId     文件ID
     * @param targetParentId 目标父目录ID
     * @return 是否移动成功
     */
    boolean moveFile(Long userId, Long fileId, Long targetParentId);

    /**
     * 获取文件夹树
     *
     * @param userId 用户ID
     * @return 文件夹树结构
     */
    List<Map<String, Object>> getFolderTree(Long userId);

    /**
     * 获取文件下载输入流
     *
     * @param userId 用户ID
     * @param fileId 文件ID
     * @return 文件输入流
     * @throws IOException IO异常
     */
    InputStream downloadFile(Long userId, Long fileId) throws IOException;

    /**
     * 搜索文件
     *
     * @param userId  用户ID
     * @param keyword 关键词
     * @return 文件列表
     */
    List<DiskFile> searchFiles(Long userId, String keyword);
}
