package com.example.disk.config;

import com.example.disk.entity.DiskFile;
import com.example.disk.entity.ShareRecord;
import com.example.disk.entity.User;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Caffeine缓存配置
 */
@Configuration
public class CacheConfig {

    @Value("${caffeine.cache.share.maximum-size:1000}")
    private int shareMaxSize;

    @Value("${caffeine.cache.share.expire-after-write:600000}")
    private long shareExpireAfterWrite;

    @Value("${caffeine.cache.user.maximum-size:500}")
    private int userMaxSize;

    @Value("${caffeine.cache.user.expire-after-write:3600000}")
    private long userExpireAfterWrite;

    @Value("${caffeine.cache.file.maximum-size:2000}")
    private int fileMaxSize;

    @Value("${caffeine.cache.file.expire-after-write:300000}")
    private long fileExpireAfterWrite;

    /**
     * 分享链接缓存（TTL 10分钟）
     */
    @Bean
    public Cache<String, ShareRecord> shareCache() {
        return Caffeine.newBuilder()
                .maximumSize(shareMaxSize)
                .expireAfterWrite(shareExpireAfterWrite, TimeUnit.MILLISECONDS)
                .recordStats()
                .build();
    }

    /**
     * 用户信息缓存（TTL 1小时）
     */
    @Bean
    public Cache<String, User> userCache() {
        return Caffeine.newBuilder()
                .maximumSize(userMaxSize)
                .expireAfterWrite(userExpireAfterWrite, TimeUnit.MILLISECONDS)
                .recordStats()
                .build();
    }

    /**
     * 文件信息缓存（TTL 5分钟）
     */
    @Bean
    public Cache<String, DiskFile> fileCache() {
        return Caffeine.newBuilder()
                .maximumSize(fileMaxSize)
                .expireAfterWrite(fileExpireAfterWrite, TimeUnit.MILLISECONDS)
                .recordStats()
                .build();
    }
}
