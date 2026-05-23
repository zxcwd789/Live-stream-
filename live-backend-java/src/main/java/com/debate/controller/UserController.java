package com.debate.controller;

import com.debate.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class UserController {

    // 获取用户列表（管理端）
    @GetMapping("/api/admin/miniprogram/users")
    public ApiResponse<Map<String, Object>> getUsers(
            @RequestParam(value = "stream_id", required = false) String streamId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        // Mock 用户数据
        List<Map<String, Object>> users = List.of(
                Map.of("id", "user-001", "nickName", "微信用户001", "totalVotes", 5, "status", "active",
                        "createdAt", Instant.now().toString()),
                Map.of("id", "user-002", "nickName", "微信用户002", "totalVotes", 3, "status", "active",
                        "createdAt", Instant.now().toString()));
        return ApiResponse.ok(Map.of("users", users, "total", users.size(), "page", page));
    }

    // 微信登录
    @PostMapping("/api/wechat-login")
    public ApiResponse<Map<String, Object>> wechatLogin(@RequestBody Map<String, Object> body) {
        // Mock 登录，返回 token
        String mockToken = "mock-token-" + System.currentTimeMillis();
        return ApiResponse.ok(Map.of(
                "token", mockToken,
                "userId", "mock-user-" + System.currentTimeMillis(),
                "nickName", "微信用户",
                "avatarUrl", "https://via.placeholder.com/100"));
    }
}
