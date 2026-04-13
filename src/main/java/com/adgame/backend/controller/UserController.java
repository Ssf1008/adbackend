package com.adgame.backend.controller;

import com.adgame.backend.common.ApiResponse;
import com.adgame.backend.dto.UpdateProfileRequest;
import com.adgame.backend.dto.WxLoginRequest;
import com.adgame.backend.model.User;
import com.adgame.backend.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/wx-login")
    public ApiResponse<Map<String, Object>> wxLogin(@RequestBody WxLoginRequest request) {
        try {
            User user = userService.wxLogin(request.getCode(), request.getNickname(), request.getAvatarUrl());
            Map<String, Object> result = new HashMap<>();
            result.put("token", "mock-token-" + user.getId());
            result.put("expiresIn", 28800);
            result.put("user", user);
            return ApiResponse.ok("登录成功", result);
        } catch (RuntimeException e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    @GetMapping("/info")
    public ApiResponse<User> info(@RequestParam Long userId) {
        User user = userService.getById(userId);
        if (user == null) {
            return ApiResponse.fail("用户不存在");
        }
        return ApiResponse.ok(user);
    }

    @PostMapping("/update")
    public ApiResponse<User> update(@RequestBody UpdateProfileRequest request) {
        User user = userService.updateProfile(request);
        if (user == null) {
            return ApiResponse.fail("用户不存在");
        }
        return ApiResponse.ok("更新成功", user);
    }
}
