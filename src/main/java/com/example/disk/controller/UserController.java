package com.example.disk.controller;

import com.example.disk.common.Result;
import com.example.disk.entity.User;
import com.example.disk.service.UserService;
import com.example.disk.util.JwtInterceptor;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(
            @RequestParam @NotBlank(message = "用户名不能为空") String username,
            @RequestParam @NotBlank(message = "密码不能为空") String password) {

        String token = userService.login(username, password);
        User user = userService.getByUsername(username);

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("user", user);

        return Result.success("登录成功", data);
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result<User> register(
            @RequestParam @NotBlank(message = "用户名不能为空") String username,
            @RequestParam @NotBlank(message = "密码不能为空") String password,
            @RequestParam(required = false) String nickname) {

        User user = userService.register(username, password, nickname);
        return Result.success("注册成功", user);
    }

    /**
     * 获取用户信息
     */
    @GetMapping("/info")
    public Result<User> getUserInfo() {
        Long userId = JwtInterceptor.getCurrentUserId();
        User user = userService.getUserInfo(userId);
        return Result.success(user);
    }
}
