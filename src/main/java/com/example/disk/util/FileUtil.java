package com.example.disk.util;

import java.security.SecureRandom;
import java.util.UUID;

/**
 * 文件工具类
 */
public class FileUtil {

    private static final String[] SIZE_UNITS = {"B", "KB", "MB", "GB", "TB"};
    private static final String SHARE_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int SHARE_CODE_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private FileUtil() {
        // 工具类禁止实例化
    }

    /**
     * 格式化文件大小
     *
     * @param size 文件大小（字节）
     * @return 格式化后的字符串
     */
    public static String formatFileSize(long size) {
        if (size <= 0) {
            return "0 B";
        }

        int digitGroups = (int) (Math.log10(size) / Math.log10(1024));
        digitGroups = Math.min(digitGroups, SIZE_UNITS.length - 1);

        return String.format("%.2f %s", size / Math.pow(1024, digitGroups), SIZE_UNITS[digitGroups]);
    }

    /**
     * 生成随机文件名（基于UUID）
     *
     * @param originalFilename 原始文件名
     * @return 随机文件名
     */
    public static String generateRandomFilename(String originalFilename) {
        String extension = getExtension(originalFilename);
        String uuid = UUID.randomUUID().toString().replace("-", "");
        if (extension.isEmpty()) {
            return uuid;
        }
        return uuid + "." + extension;
    }

    /**
     * 获取文件扩展名
     *
     * @param filename 文件名
     * @return 扩展名（不含点）
     */
    public static String getExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "";
        }
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex < 0 || lastDotIndex == filename.length() - 1) {
            return "";
        }
        return filename.substring(lastDotIndex + 1).toLowerCase();
    }

    /**
     * 生成分享短码（8位随机字符）
     *
     * @return 分享短码
     */
    public static String generateShareCode() {
        StringBuilder sb = new StringBuilder(SHARE_CODE_LENGTH);
        for (int i = 0; i < SHARE_CODE_LENGTH; i++) {
            int index = RANDOM.nextInt(SHARE_CODE_CHARS.length());
            sb.append(SHARE_CODE_CHARS.charAt(index));
        }
        return sb.toString();
    }

    /**
     * 获取文件的MIME类型（简化判断
     *
     * @param filename 文件名
     * @return MIME类型
     */
    public static String getContentType(String filename) {
        String extension = getExtension(filename);
        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "bmp" -> "image/bmp";
            case "webp" -> "image/webp";
            case "mp4" -> "video/mp4";
            case "avi" -> "video/x-msvideo";
            case "mov" -> "video/quicktime";
            case "mp3" -> "audio/mpeg";
            case "wav" -> "audio/wav";
            case "flac" -> "audio/flac";
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls" -> "application/vnd.ms-excel";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "ppt" -> "application/vnd.ms-powerpoint";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "txt" -> "text/plain";
            case "html", "htm" -> "text/html";
            case "css" -> "text/css";
            case "js" -> "application/javascript";
            case "json" -> "application/json";
            case "xml" -> "application/xml";
            case "zip" -> "application/zip";
            case "rar" -> "application/x-rar-compressed";
            case "7z" -> "application/x-7z-compressed";
            default -> "application/octet-stream";
        };
    }

    /**
     * 判断是否为图片文件
     *
     * @param contentType MIME类型
     * @return 是否为图片
     */
    public static boolean isImage(String contentType) {
        return contentType != null && contentType.startsWith("image/");
    }

    /**
     * 判断是否为视频文件
     *
     * @param contentType MIME类型
     * @return 是否为视频
     */
    public static boolean isVideo(String contentType) {
        return contentType != null && contentType.startsWith("video/");
    }

    /**
     * 判断是否为音频文件
     *
     * @param contentType MIME类型
     * @return 是否为音频
     */
    public static boolean isAudio(String contentType) {
        return contentType != null && contentType.startsWith("audio/");
    }
}
