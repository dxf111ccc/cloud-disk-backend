package com.example.disk.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.disk.common.BusinessException;
import com.example.disk.entity.User;
import com.example.disk.mapper.UserMapper;
import com.example.disk.service.UserService;
import com.example.disk.util.JwtUtil;
import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 用户服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final Cache<String, User> userCache;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public String login(String username, String password) {
        User user = getByUsername(username);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        if (user.getStatus() != 1) {
            throw new BusinessException("账号已被禁用");
        }

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException("密码错误");
        }

        // 更新用户信息（记录最后登录时间等可以在这里扩展）
        log.info("用户登录成功: userId={}, username={}", user.getId(), username);

        return jwtUtil.generateToken(user.getId(), user.getUsername());
    }

    @Override
    public User register(String username, String password, String nickname) {
        // 检查用户名是否已存在
        User existingUser = getByUsername(username);
        if (existingUser != null) {
            throw new BusinessException("用户名已存在");
        }

        // 校验用户名和密码
        if (username == null || username.length() < 3 || username.length() > 20) {
            throw new BusinessException("用户名长度应为3-20个字符");
        }
        if (password == null || password.length() < 6) {
            throw new BusinessException("密码长度不能少于6位");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname != null ? nickname : username);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());

        userMapper.insert(user);

        log.info("用户注册成功: userId={}, username={}", user.getId(), username);

        return user;
    }

    @Override
    public User getUserInfo(Long userId) {
        String cacheKey = "user:" + userId;
        User cachedUser = userCache.getIfPresent(cacheKey);
        if (cachedUser != null) {
            return cachedUser;
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        userCache.put(cacheKey, user);
        return user;
    }

    @Override
    public User getByUsername(String username) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        return userMapper.selectOne(wrapper);
    }
}
