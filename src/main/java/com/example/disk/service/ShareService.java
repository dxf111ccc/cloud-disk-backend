package com.example.disk.service;

import com.example.disk.entity.ShareRecord;

import java.util.List;
import java.util.Map;

/**
 * 分享服务接口
 */
public interface ShareService {

    /**
     * 创建分享
     *
     * @param userId     用户ID
     * @param fileId     文件ID
     * @param shareType  分享类型: PUBLIC/PRIVATE
     * @param password   分享密码（私密分享时需要）
     * @param expireDays 有效期天数，null表示永久有效
     * @return 分享记录
     */
    ShareRecord createShare(Long userId, Long fileId, String shareType, String password, Integer expireDays);

    /**
     * 获取分享详情
     *
     * @param shareCode 分享码
     * @return 分享详情（包含文件信息）
     */
    Map<String, Object> getShareDetail(String shareCode);

    /**
     * 访问分享（验证密码，获取文件信息）
     *
     * @param shareCode 分享码
     * @param password  分享密码
     * @return 分享文件信息
     */
    Map<String, Object> accessShare(String shareCode, String password);

    /**
     * 删除分享
     *
     * @param userId 用户ID
     * @param shareId 分享ID
     * @return 是否删除成功
     */
    boolean deleteShare(Long userId, Long shareId);

    /**
     * 获取用户分享列表
     *
     * @param userId 用户ID
     * @return 分享列表
     */
    List<ShareRecord> listShares(Long userId);

    /**
     * 检查分享密码是否正确
     *
     * @param shareCode 分享码
     * @param password  密码
     * @return 是否正确
     */
    boolean checkSharePassword(String shareCode, String password);
}
