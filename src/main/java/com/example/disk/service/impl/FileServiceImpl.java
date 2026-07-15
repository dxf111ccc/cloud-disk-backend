package com.example.disk.service.impl;

import com.example.disk.common.BusinessException;
import com.example.disk.entity.DiskFile;
import com.example.disk.mapper.FileMapper;
import com.example.disk.service.FileService;
import com.example.disk.storage.FileStorageService;
import com.example.disk.util.FileUtil;
import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 文件服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    private final FileMapper fileMapper;
    private final FileStorageService fileStorageService;
    private final Cache<String, DiskFile> fileCache;

    @Override
    public DiskFile createFolder(Long userId, Long parentId, String name) {
        // 校验参数
        if (name == null || name.trim().isEmpty()) {
            throw new BusinessException("文件夹名称不能为空");
        }
        if (name.length() > 100) {
            throw new BusinessException("文件夹名称不能超过100个字符");
        }

        // 校验父目录是否存在且为文件夹
        if (parentId != null && parentId > 0) {
            DiskFile parent = getFileById(userId, parentId);
            if (parent == null) {
                throw new BusinessException("父目录不存在");
            }
            if (!"FOLDER".equals(parent.getType())) {
                throw new BusinessException("父目录不是文件夹");
            }
        } else {
            parentId = 0L;
        }

        // 检查同名文件/文件夹是否已存在
        if (existsByName(userId, parentId, name)) {
            throw new BusinessException("该名称已存在");
        }

        DiskFile folder = new DiskFile();
        folder.setUserId(userId);
        folder.setParentId(parentId);
        folder.setName(name.trim());
        folder.setType("FOLDER");
        folder.setFileSize(0L);
        folder.setStatus(1);
        folder.setCreateTime(LocalDateTime.now());
        folder.setUpdateTime(LocalDateTime.now());

        fileMapper.insert(folder);
        log.info("创建文件夹成功: userId={}, parentId={}, folderId={}, name={}",
                userId, parentId, folder.getId(), name);

        return folder;
    }

    @Override
    public List<DiskFile> listFiles(Long userId, Long parentId) {
        if (parentId == null) {
            parentId = 0L;
        }
        return fileMapper.selectFilesByParentId(userId, parentId);
    }

    @Override
    public DiskFile getFileById(Long userId, Long fileId) {
        String cacheKey = "file:" + userId + ":" + fileId;
        DiskFile cachedFile = fileCache.getIfPresent(cacheKey);
        if (cachedFile != null) {
            return cachedFile;
        }

        DiskFile file = fileMapper.selectById(fileId);
        if (file == null || file.getUserId().longValue() != userId.longValue() || file.getStatus() != 1) {
            return null;
        }

        fileCache.put(cacheKey, file);
        return file;
    }

    @Override
    public DiskFile uploadFile(Long userId, Long parentId, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }

        // 校验父目录
        if (parentId == null) {
            parentId = 0L;
        }
        if (parentId > 0) {
            DiskFile parent = getFileById(userId, parentId);
            if (parent == null || !"FOLDER".equals(parent.getType())) {
                throw new BusinessException("目标文件夹不存在");
            }
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isEmpty()) {
            originalFilename = "unnamed";
        }

        // 检查同名文件
        String finalName = originalFilename;
        if (existsByName(userId, parentId, finalName)) {
            String baseName = FileUtil.getExtension(finalName).isEmpty()
                    ? finalName
                    : finalName.substring(0, finalName.lastIndexOf('.'));
            String ext = FileUtil.getExtension(finalName);
            int counter = 1;
            while (existsByName(userId, parentId, finalName)) {
                finalName = baseName + "(" + counter + ")" + (ext.isEmpty() ? "" : "." + ext);
                counter++;
            }
        }

        // 生成存储路径
        String relativePath = userId + "/" + UUID.randomUUID().toString().replace("-", "")
                + "." + FileUtil.getExtension(originalFilename);

        // 存储文件
        fileStorageService.upload(userId, file, relativePath);

        // 创建文件记录
        DiskFile diskFile = new DiskFile();
        diskFile.setUserId(userId);
        diskFile.setParentId(parentId);
        diskFile.setName(finalName);
        diskFile.setType("FILE");
        diskFile.setFileSize(file.getSize());
        diskFile.setFilePath(relativePath);
        diskFile.setContentType(file.getContentType());
        diskFile.setStatus(1);
        diskFile.setCreateTime(LocalDateTime.now());
        diskFile.setUpdateTime(LocalDateTime.now());

        fileMapper.insert(diskFile);
        log.info("文件上传成功: userId={}, fileId={}, name={}, size={}",
                userId, diskFile.getId(), finalName, file.getSize());

        return diskFile;
    }

    @Override
    public Map<String, Object> uploadChunk(Long userId, String uploadId, int chunkIndex, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("分片文件不能为空");
        }

        fileStorageService.uploadChunk(userId, file, uploadId, chunkIndex);

        Map<String, Object> result = new HashMap<>();
        result.put("uploadId", uploadId);
        result.put("chunkIndex", chunkIndex);
        result.put("success", true);

        return result;
    }

    @Override
    public DiskFile mergeChunks(Long userId, Long parentId, String uploadId, String filename,
                                int totalChunks, long totalSize) throws IOException {
        if (parentId == null) {
            parentId = 0L;
        }
        if (parentId > 0) {
            DiskFile parent = getFileById(userId, parentId);
            if (parent == null || !"FOLDER".equals(parent.getType())) {
                throw new BusinessException("目标文件夹不存在");
            }
        }

        // 检查同名文件
        String finalName = filename;
        if (existsByName(userId, parentId, finalName)) {
            String baseName = FileUtil.getExtension(finalName).isEmpty()
                    ? finalName
                    : finalName.substring(0, finalName.lastIndexOf('.'));
            String ext = FileUtil.getExtension(finalName);
            int counter = 1;
            while (existsByName(userId, parentId, finalName)) {
                finalName = baseName + "(" + counter + ")" + (ext.isEmpty() ? "" : "." + ext);
                counter++;
            }
        }

        // 生成存储路径
        String relativePath = userId + "/" + UUID.randomUUID().toString().replace("-", "")
                + "." + FileUtil.getExtension(filename);

        // 合并分片
        fileStorageService.mergeChunks(userId, uploadId, totalChunks, relativePath);

        // 创建文件记录
        DiskFile diskFile = new DiskFile();
        diskFile.setUserId(userId);
        diskFile.setParentId(parentId);
        diskFile.setName(finalName);
        diskFile.setType("FILE");
        diskFile.setFileSize(totalSize);
        diskFile.setFilePath(relativePath);
        diskFile.setContentType(FileUtil.getContentType(filename));
        diskFile.setStatus(1);
        diskFile.setCreateTime(LocalDateTime.now());
        diskFile.setUpdateTime(LocalDateTime.now());

        fileMapper.insert(diskFile);
        log.info("分片合并成功: userId={}, fileId={}, name={}, size={}",
                userId, diskFile.getId(), finalName, totalSize);

        return diskFile;
    }

    @Override
    public boolean checkChunk(Long userId, String uploadId, int chunkIndex) {
        return fileStorageService.chunkExists(userId, uploadId, chunkIndex);
    }

    @Override
    @Transactional
    public boolean deleteFile(Long userId, Long fileId) {
        DiskFile file = getFileById(userId, fileId);
        if (file == null) {
            throw new BusinessException("文件不存在");
        }

        // 如果是文件夹，递归删除子文件
        if ("FOLDER".equals(file.getType())) {
            deleteFolderRecursive(userId, fileId);
        } else {
            // 删除物理文件
            if (file.getFilePath() != null) {
                fileStorageService.delete(file.getFilePath());
            }
            // 标记删除
            file.setStatus(0);
            file.setUpdateTime(LocalDateTime.now());
            fileMapper.updateById(file);
        }

        // 清除缓存
        fileCache.invalidate("file:" + userId + ":" + fileId);

        log.info("文件删除成功: userId={}, fileId={}", userId, fileId);
        return true;
    }

    /**
     * 递归删除文件夹及其内容
     */
    private void deleteFolderRecursive(Long userId, Long folderId) {
        List<DiskFile> children = fileMapper.selectFilesByParentId(userId, folderId);
        for (DiskFile child : children) {
            if ("FOLDER".equals(child.getType())) {
                deleteFolderRecursive(userId, child.getId());
            } else {
                if (child.getFilePath() != null) {
                    fileStorageService.delete(child.getFilePath());
                }
                child.setStatus(0);
                child.setUpdateTime(LocalDateTime.now());
                fileMapper.updateById(child);
                fileCache.invalidate("file:" + userId + ":" + child.getId());
            }
        }

        DiskFile folder = fileMapper.selectById(folderId);
        if (folder != null) {
            folder.setStatus(0);
            folder.setUpdateTime(LocalDateTime.now());
            fileMapper.updateById(folder);
            fileCache.invalidate("file:" + userId + ":" + folderId);
        }
    }

    @Override
    public DiskFile renameFile(Long userId, Long fileId, String newName) {
        if (newName == null || newName.trim().isEmpty()) {
            throw new BusinessException("名称不能为空");
        }

        DiskFile file = getFileById(userId, fileId);
        if (file == null) {
            throw new BusinessException("文件不存在");
        }

        // 检查新名称是否与同目录下其他文件重名
        if (!file.getName().equals(newName.trim()) && existsByName(userId, file.getParentId(), newName.trim())) {
            throw new BusinessException("该名称已存在");
        }

        file.setName(newName.trim());
        file.setUpdateTime(LocalDateTime.now());
        fileMapper.updateById(file);

        // 更新缓存
        fileCache.put("file:" + userId + ":" + fileId, file);

        log.info("文件重命名成功: userId={}, fileId={}, oldName={}, newName={}",
                userId, fileId, file.getName(), newName);

        return file;
    }

    @Override
    public boolean moveFile(Long userId, Long fileId, Long targetParentId) {
        DiskFile file = getFileById(userId, fileId);
        if (file == null) {
            throw new BusinessException("文件不存在");
        }

        if (targetParentId == null) {
            targetParentId = 0L;
        }

        // 不能移动到自己下面
        if (fileId.equals(targetParentId)) {
            throw new BusinessException("不能将文件移动到自身目录下");
        }

        // 校验目标目录
        if (targetParentId > 0) {
            DiskFile targetFolder = getFileById(userId, targetParentId);
            if (targetFolder == null || !"FOLDER".equals(targetFolder.getType())) {
                throw new BusinessException("目标文件夹不存在");
            }

            // 检查是否移动到子目录（防止循环）
            if (isChildFolder(userId, fileId, targetParentId)) {
                throw new BusinessException("不能将文件夹移动到其子目录下");
            }
        }

        // 检查目标目录下是否有同名文件
        if (existsByName(userId, targetParentId, file.getName())) {
            throw new BusinessException("目标目录下已存在同名文件");
        }

        file.setParentId(targetParentId);
        file.setUpdateTime(LocalDateTime.now());
        fileMapper.updateById(file);

        // 更新缓存
        fileCache.put("file:" + userId + ":" + fileId, file);

        log.info("文件移动成功: userId={}, fileId={}, fromParentId={}, toParentId={}",
                userId, fileId, file.getParentId(), targetParentId);

        return true;
    }

    /**
     * 检查目标目录是否是指定文件夹的子目录
     */
    private boolean isChildFolder(Long userId, Long parentId, Long targetId) {
        DiskFile target = getFileById(userId, targetId);
        while (target != null && target.getParentId() != null && target.getParentId() > 0) {
            if (target.getParentId().equals(parentId)) {
                return true;
            }
            target = getFileById(userId, target.getParentId());
        }
        return false;
    }

    @Override
    public List<Map<String, Object>> getFolderTree(Long userId) {
        List<DiskFile> allFolders = fileMapper.selectAllFolders(userId);

        // 构建映射
        Map<Long, Map<String, Object>> nodeMap = new LinkedHashMap<>();
        for (DiskFile folder : allFolders) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", folder.getId());
            node.put("name", folder.getName());
            node.put("parentId", folder.getParentId());
            node.put("children", new ArrayList<Map<String, Object>>());
            nodeMap.put(folder.getId(), node);
        }

        // 构建树
        List<Map<String, Object>> roots = new ArrayList<>();
        for (Map<String, Object> node : nodeMap.values()) {
            Long parentId = (Long) node.get("parentId");
            if (parentId == null || parentId == 0) {
                roots.add(node);
            } else {
                Map<String, Object> parentNode = nodeMap.get(parentId);
                if (parentNode != null) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> children = (List<Map<String, Object>>) parentNode.get("children");
                    children.add(node);
                } else {
                    roots.add(node);
                }
            }
        }

        return roots;
    }

    @Override
    public InputStream downloadFile(Long userId, Long fileId) throws IOException {
        DiskFile file = getFileById(userId, fileId);
        if (file == null) {
            throw new BusinessException("文件不存在");
        }
        if ("FOLDER".equals(file.getType())) {
            throw new BusinessException("不能下载文件夹");
        }
        if (file.getFilePath() == null) {
            throw new BusinessException("文件路径无效");
        }

        return fileStorageService.download(file.getFilePath());
    }

    @Override
    public List<DiskFile> searchFiles(Long userId, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return fileMapper.searchFiles(userId, keyword.trim());
    }

    /**
     * 检查指定目录下是否存在同名文件/文件夹
     */
    private boolean existsByName(Long userId, Long parentId, String name) {
        List<DiskFile> files = fileMapper.selectFilesByParentId(userId, parentId);
        return files.stream().anyMatch(f -> f.getName().equals(name));
    }
}
