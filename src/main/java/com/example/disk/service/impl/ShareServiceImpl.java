package com.example.disk.service.impl;

import com.example.disk.common.BusinessException;
import com.example.disk.entity.DiskFile;
import com.example.disk.entity.ShareRecord;
import com.example.disk.entity.User;
import com.example.disk.mapper.ShareMapper;
import com.example.disk.service.FileService;
import com.example.disk.service.ShareService;
import com.example.disk.service.UserService;
import com.example.disk.util.FileUtil;
import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 分享服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShareServiceImpl implements ShareService {

    private final ShareMapper shareMapper;
    private final FileService fileService;
    private final UserService userService;
    private final Cache<String, ShareRecord> shareCache;

    @Override
    public ShareRecord createShare(Long userId, Long fileId, String shareType, String password, Integer expireDays) {
        // 校验文件是否存在
        DiskFile file = fileService.getFileById(userId, fileId);
        if (file == null) {
            throw new BusinessException("文件不存在");
        }

        // 校验分享类型
        if (shareType == null) {
            shareType = "PUBLIC";
        }
        if (!"PUBLIC".equals(shareType) && !"PRIVATE".equals(shareType)) {
            throw new BusinessException("无效的分享类型");
        }

        // 私密分享需要密码
        if ("PRIVATE".equals(shareType) && (password == null || password.length() < 4)) {
            throw new BusinessException("私密分享需要设置至少4位密码");
        }

        // 生成分享码
        String shareCode = generateUniqueShareCode();

        ShareRecord share = new ShareRecord();
        share.setUserId(userId);
        share.setFileId(fileId);
        share.setShareCode(shareCode);
        share.setShareType(shareType);
        share.setPassword("PRIVATE".equals(shareType) ? password : null);
        share.setViewCount(0);
        share.setStatus(1);
        share.setCreateTime(LocalDateTime.now());

        // 设置过期时间
        if (expireDays != null && expireDays > 0) {
            share.setExpireTime(LocalDateTime.now().plusDays(expireDays));
        }

        shareMapper.insert(share);

        // 清除缓存
        shareCache.invalidate("share:" + shareCode);

        log.info("创建分享成功: userId={}, fileId={}, shareCode={}, shareType={}",
                userId, fileId, shareCode, shareType);

        return share;
    }

    @Override
    public Map<String, Object> getShareDetail(String shareCode) {
        ShareRecord share = getShareByCode(shareCode);
        if (share == null) {
            throw new BusinessException("分享链接不存在或已失效");
        }

        // 检查是否过期
        if (share.getExpireTime() != null && share.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException("分享链接已过期");
        }

        // 获取文件信息（需要文件所有者权限）
        DiskFile file = fileService.getFileById(share.getUserId(), share.getFileId());
        if (file == null) {
            throw new BusinessException("分享的文件不存在");
        }

        // 获取分享者信息
        User user = userService.getUserInfo(share.getUserId());

        Map<String, Object> result = new HashMap<>();
        result.put("shareCode", share.getShareCode());
        result.put("shareType", share.getShareType());
        result.put("hasPassword", share.getPassword() != null && !share.getPassword().isEmpty());
        result.put("expireTime", share.getExpireTime());
        result.put("viewCount", share.getViewCount());
        result.put("createTime", share.getCreateTime());

        // 文件信息
        Map<String, Object> fileInfo = new HashMap<>();
        fileInfo.put("id", file.getId());
        fileInfo.put("name", file.getName());
        fileInfo.put("type", file.getType());
        fileInfo.put("fileSize", file.getFileSize());
        fileInfo.put("contentType", file.getContentType());
        result.put("file", fileInfo);

        // 分享者信息
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("nickname", user.getNickname());
        userInfo.put("avatar", user.getAvatar());
        result.put("sharer", userInfo);

        return result;
    }

    @Override
    public Map<String, Object> accessShare(String shareCode, String password) {
        ShareRecord share = getShareByCode(shareCode);
        if (share == null) {
            throw new BusinessException("分享链接不存在或已失效");
        }

        // 检查是否过期
        if (share.getExpireTime() != null && share.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException("分享链接已过期");
        }

        // 私密分享需要验证密码
        if ("PRIVATE".equals(share.getShareType())) {
            if (password == null || password.isEmpty()) {
                throw new BusinessException(403, "请输入分享密码");
            }
            if (!password.equals(share.getPassword())) {
                throw new BusinessException(403, "分享密码错误");
            }
        }

        // 增加访问次数
        shareMapper.incrementViewCount(share.getId());
        share.setViewCount(share.getViewCount() + 1);

        // 更新缓存
        shareCache.put("share:" + shareCode, share);

        // 获取文件信息
        DiskFile file = fileService.getFileById(share.getUserId(), share.getFileId());

        Map<String, Object> result = new HashMap<>();
        result.put("fileId", file.getId());
        result.put("fileName", file.getName());
        result.put("fileType", file.getType());
        result.put("fileSize", file.getFileSize());
        result.put("contentType", file.getContentType());
        result.put("filePath", file.getFilePath());
        result.put("userId", share.getUserId());

        log.info("访问分享成功: shareCode={}, fileId={}", shareCode, share.getFileId());

        return result;
    }

    @Override
    public boolean deleteShare(Long userId, Long shareId) {
        ShareRecord share = shareMapper.selectById(shareId);
        if (share == null) {
            throw new BusinessException("分享不存在");
        }
        if (!share.getUserId().equals(userId)) {
            throw new BusinessException("无权删除此分享");
        }

        share.setStatus(0);
        shareMapper.updateById(share);

        // 清除缓存
        shareCache.invalidate("share:" + share.getShareCode());

        log.info("删除分享成功: userId={}, shareId={}, shareCode={}",
                userId, shareId, share.getShareCode());

        return true;
    }

    @Override
    public List<ShareRecord> listShares(Long userId) {
        return shareMapper.selectByUserId(userId);
    }

    @Override
    public boolean checkSharePassword(String shareCode, String password) {
        ShareRecord share = getShareByCode(shareCode);
        if (share == null) {
            return false;
        }
        if (!"PRIVATE".equals(share.getShareType())) {
            return true;
        }
        return share.getPassword() != null && share.getPassword().equals(password);
    }

    /**
     * 根据分享码获取分享记录（带缓存）
     */
    private ShareRecord getShareByCode(String shareCode) {
        String cacheKey = "share:" + shareCode;
        ShareRecord cached = shareCache.getIfPresent(cacheKey);
        if (cached != null) {
            return cached;
        }

        ShareRecord share = shareMapper.selectByShareCode(shareCode);
        if (share != null && share.getStatus() == 1) {
            shareCache.put(cacheKey, share);
            return share;
        }

        return null;
    }

    /**
     * 生成唯一的分享码
     */
    private String generateUniqueShareCode() {
        String shareCode;
        int maxAttempts = 10;
        for (int i = 0; i < maxAttempts; i++) {
            shareCode = FileUtil.generateShareCode();
            ShareRecord existing = shareMapper.selectByShareCode(shareCode);
            if (existing == null) {
                return shareCode;
            }
        }
        // 极端情况下使用UUID
        return FileUtil.generateShareCode() + System.currentTimeMillis();
    }
}
