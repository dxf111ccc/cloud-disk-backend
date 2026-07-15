package com.example.disk.controller;

import com.example.disk.common.Result;
import com.example.disk.entity.ShareRecord;
import com.example.disk.service.ShareService;
import com.example.disk.util.JwtInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 分享控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/share")
@RequiredArgsConstructor
public class ShareController {

    private final ShareService shareService;

    /**
     * 创建分享
     */
    @PostMapping("/create")
    public Result<ShareRecord> createShare(
            @RequestParam Long fileId,
            @RequestParam(defaultValue = "PUBLIC") String shareType,
            @RequestParam(required = false) String password,
            @RequestParam(required = false) Integer expireDays) {

        Long userId = JwtInterceptor.getCurrentUserId();
        ShareRecord share = shareService.createShare(userId, fileId, shareType, password, expireDays);
        return Result.success("分享创建成功", share);
    }

    /**
     * 获取分享详情（无需登录）
     */
    @GetMapping("/public/{code}")
    public Result<Map<String, Object>> getShareDetail(@PathVariable String code) {
        Map<String, Object> detail = shareService.getShareDetail(code);
        return Result.success(detail);
    }

    /**
     * 访问分享（验证密码，获取文件信息）
     */
    @PostMapping("/public/{code}/access")
    public Result<Map<String, Object>> accessShare(
            @PathVariable String code,
            @RequestParam(required = false) String password) {

        Map<String, Object> result = shareService.accessShare(code, password);
        return Result.success(result);
    }

    /**
     * 验证分享密码
     */
    @PostMapping("/public/{code}/check-password")
    public Result<Boolean> checkSharePassword(
            @PathVariable String code,
            @RequestParam String password) {

        boolean valid = shareService.checkSharePassword(code, password);
        return Result.success(valid);
    }

    /**
     * 删除分享
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteShare(@PathVariable Long id) {
        Long userId = JwtInterceptor.getCurrentUserId();
        shareService.deleteShare(userId, id);
        return Result.success("分享已取消", null);
    }

    /**
     * 获取我的分享列表
     */
    @GetMapping("/list")
    public Result<List<ShareRecord>> listShares() {
        Long userId = JwtInterceptor.getCurrentUserId();
        List<ShareRecord> shares = shareService.listShares(userId);
        return Result.success(shares);
    }
}
