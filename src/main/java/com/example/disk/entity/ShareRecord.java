package com.example.disk.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分享记录实体类
 */
@Data
@TableName("shares")
public class ShareRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 分享用户ID
     */
    private Long userId;

    /**
     * 分享的文件ID
     */
    private Long fileId;

    /**
     * 分享短码
     */
    private String shareCode;

    /**
     * 分享类型: PUBLIC-公开, PRIVATE-私密
     */
    private String shareType;

    /**
     * 分享密码(私密分享) - JSON序列化时忽略
     */
    @JsonIgnore
    private String password;

    /**
     * 过期时间, NULL表示永久有效
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expireTime;

    /**
     * 访问次数
     */
    private Integer viewCount;

    /**
     * 状态: 1-有效, 0-已取消
     */
    private Integer status;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
