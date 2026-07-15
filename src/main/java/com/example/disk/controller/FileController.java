package com.example.disk.controller;

import com.example.disk.common.Result;
import com.example.disk.entity.DiskFile;
import com.example.disk.service.FileService;
import com.example.disk.util.JwtInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 文件控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    /**
     * 获取文件列表
     */
    @GetMapping("/list")
    public Result<List<DiskFile>> listFiles(
            @RequestParam(required = false, defaultValue = "0") Long parentId) {

        Long userId = JwtInterceptor.getCurrentUserId();
        List<DiskFile> files = fileService.listFiles(userId, parentId);
        return Result.success(files);
    }

    /**
     * 创建文件夹
     */
    @PostMapping("/folder")
    public Result<DiskFile> createFolder(
            @RequestParam(required = false, defaultValue = "0") Long parentId,
            @RequestParam String name) {

        Long userId = JwtInterceptor.getCurrentUserId();
        DiskFile folder = fileService.createFolder(userId, parentId, name);
        return Result.success("文件夹创建成功", folder);
    }

    /**
     * 上传文件（单文件上传）
     */
    @PostMapping("/upload")
    public Result<DiskFile> uploadFile(
            @RequestParam(required = false, defaultValue = "0") Long parentId,
            @RequestParam("file") MultipartFile file) throws IOException {

        Long userId = JwtInterceptor.getCurrentUserId();
        DiskFile diskFile = fileService.uploadFile(userId, parentId, file);
        return Result.success("上传成功", diskFile);
    }

    /**
     * 上传分片
     */
    @PostMapping("/upload/chunk")
    public Result<Map<String, Object>> uploadChunk(
            @RequestParam String uploadId,
            @RequestParam int chunkIndex,
            @RequestParam("file") MultipartFile file) throws IOException {

        Long userId = JwtInterceptor.getCurrentUserId();
        Map<String, Object> result = fileService.uploadChunk(userId, uploadId, chunkIndex, file);
        return Result.success(result);
    }

    /**
     * 检查分片是否已上传（秒传）
     */
    @GetMapping("/upload/chunk/check")
    public Result<Boolean> checkChunk(
            @RequestParam String uploadId,
            @RequestParam int chunkIndex) {

        Long userId = JwtInterceptor.getCurrentUserId();
        boolean exists = fileService.checkChunk(userId, uploadId, chunkIndex);
        return Result.success(exists);
    }

    /**
     * 合并分片
     */
    @PostMapping("/upload/merge")
    public Result<DiskFile> mergeChunks(
            @RequestParam(required = false, defaultValue = "0") Long parentId,
            @RequestParam String uploadId,
            @RequestParam String filename,
            @RequestParam int totalChunks,
            @RequestParam long totalSize) throws IOException {

        Long userId = JwtInterceptor.getCurrentUserId();
        DiskFile diskFile = fileService.mergeChunks(userId, parentId, uploadId, filename, totalChunks, totalSize);
        return Result.success("上传成功", diskFile);
    }

    /**
     * 下载文件
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadFile(@PathVariable Long id) throws IOException {
        Long userId = JwtInterceptor.getCurrentUserId();
        DiskFile file = fileService.getFileById(userId, id);

        if (file == null) {
            return ResponseEntity.notFound().build();
        }

        try (InputStream inputStream = fileService.downloadFile(userId, id)) {
            byte[] content = inputStream.readAllBytes();

            String encodedFileName = URLEncoder.encode(file.getName(), StandardCharsets.UTF_8)
                    .replaceAll("\\+", "%20");

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename*=UTF-8''" + encodedFileName)
                    .contentType(MediaType.parseMediaType(
                            file.getContentType() != null ? file.getContentType() : "application/octet-stream"))
                    .contentLength(file.getFileSize())
                    .body(content);
        }
    }

    /**
     * 删除文件/文件夹
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteFile(@PathVariable Long id) {
        Long userId = JwtInterceptor.getCurrentUserId();
        fileService.deleteFile(userId, id);
        return Result.success("删除成功", null);
    }

    /**
     * 重命名文件/文件夹
     */
    @PutMapping("/{id}/rename")
    public Result<DiskFile> renameFile(
            @PathVariable Long id,
            @RequestParam String newName) {

        Long userId = JwtInterceptor.getCurrentUserId();
        DiskFile file = fileService.renameFile(userId, id, newName);
        return Result.success("重命名成功", file);
    }

    /**
     * 移动文件/文件夹
     */
    @PostMapping("/{id}/move")
    public Result<Void> moveFile(
            @PathVariable Long id,
            @RequestParam Long targetParentId) {

        Long userId = JwtInterceptor.getCurrentUserId();
        fileService.moveFile(userId, id, targetParentId);
        return Result.success("移动成功", null);
    }

    /**
     * 获取文件夹树
     */
    @GetMapping("/tree")
    public Result<List<Map<String, Object>>> getFolderTree() {
        Long userId = JwtInterceptor.getCurrentUserId();
        List<Map<String, Object>> tree = fileService.getFolderTree(userId);
        return Result.success(tree);
    }

    /**
     * 搜索文件
     */
    @GetMapping("/search")
    public Result<List<DiskFile>> searchFiles(@RequestParam String keyword) {
        Long userId = JwtInterceptor.getCurrentUserId();
        List<DiskFile> files = fileService.searchFiles(userId, keyword);
        return Result.success(files);
    }

    /**
     * 获取文件详情
     */
    @GetMapping("/{id}")
    public Result<DiskFile> getFileDetail(@PathVariable Long id) {
        Long userId = JwtInterceptor.getCurrentUserId();
        DiskFile file = fileService.getFileById(userId, id);
        if (file == null) {
            return Result.notFound("文件不存在");
        }
        return Result.success(file);
    }
}
