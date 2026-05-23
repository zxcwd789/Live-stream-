package com.debate.controller;

import com.debate.common.ApiResponse;
import com.debate.model.*;
import com.debate.store.MockDataStore;
import com.debate.websocket.DebateWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequiredArgsConstructor
public class AdminController {

    private final MockDataStore dataStore;
    private final DebateWebSocketHandler wsHandler;

    // ==================== 辩论设置 ====================

    @GetMapping("/api/admin/debate")
    public ApiResponse<DebateSettings> getDebateSettings() {
        return ApiResponse.ok(dataStore.getDebateSettings());
    }

    @PutMapping("/api/admin/debate")
    public ApiResponse<DebateSettings> updateDebateSettings(@RequestBody Map<String, Object> body) {
        DebateSettings settings = dataStore.updateDebateSettings(body);
        wsHandler.broadcast("debate-updated", Map.of(
                "debate", settings,
                "timestamp", Instant.now().toString()));
        return ApiResponse.ok(settings);
    }

    // ==================== 用户管理 ====================

    @GetMapping("/api/admin/users")
    public ApiResponse<Map<String, Object>> getUsers() {
        List<User> users = dataStore.getAllUsers();
        return ApiResponse.ok(Map.of("users", users, "total", users.size()));
    }

    @GetMapping("/api/admin/users/{id}")
    public ResponseEntity<ApiResponse<User>> getUserById(@PathVariable String id) {
        User user = dataStore.getUserById(id);
        if (user == null) {
            return ResponseEntity.status(404).body(ApiResponse.notFound("用户不存在"));
        }
        return ResponseEntity.ok(ApiResponse.ok(user));
    }

    // ==================== 直播控制（管理端） ====================

    @PostMapping("/api/admin/live/control")
    public ResponseEntity<ApiResponse<Map<String, Object>>> adminLiveControl(@RequestBody Map<String, Object> body) {
        String action = (String) body.get("action");
        if ("start".equals(action)) {
            String streamUrl = (String) body.get("streamUrl");
            if (streamUrl == null) {
                Stream active = dataStore.getAllStreams().stream()
                        .filter(Stream::isEnabled).findFirst().orElse(null);
                if (active == null) {
                    return ResponseEntity.badRequest().body(ApiResponse.badRequest("没有可用的直播流"));
                }
                streamUrl = active.getUrl();
            }
            wsHandler.broadcast("live-status-changed", Map.of(
                    "status", "started", "streamUrl", streamUrl, "timestamp", Instant.now().toString()));
            return ResponseEntity.ok(ApiResponse.ok("直播已开始", Map.of(
                    "success", true, "status", "started", "streamUrl", streamUrl)));
        } else if ("stop".equals(action)) {
            wsHandler.broadcast("live-status-changed", Map.of(
                    "status", "stopped", "timestamp", Instant.now().toString()));
            return ResponseEntity.ok(ApiResponse.ok("直播已停止", Map.of(
                    "success", true, "status", "stopped")));
        }
        return ResponseEntity.badRequest().body(ApiResponse.badRequest("无效的操作"));
    }

    // ==================== 直播计划 ====================

    @PostMapping("/api/admin/live/schedule")
    public ResponseEntity<ApiResponse<Map<String, Object>>> setLiveSchedule(@RequestBody Map<String, Object> body) {
        String scheduledStartTime = (String) body.get("scheduledStartTime");
        if (scheduledStartTime == null) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("请设置直播开始时间"));
        }
        LiveSchedule schedule = dataStore.updateLiveSchedule(body);
        schedule.setScheduled(true);
        wsHandler.broadcast("live-schedule-updated", Map.of(
                "schedule", schedule, "timestamp", Instant.now().toString()));
        return ResponseEntity.ok(ApiResponse.ok("直播计划已设置", Map.of(
                "success", true, "message", "直播计划已设置", "data", schedule)));
    }

    @GetMapping("/api/admin/live/schedule")
    public ApiResponse<Map<String, Object>> getLiveSchedule() {
        return ApiResponse.ok(Map.of("success", true, "data", dataStore.getLiveSchedule()));
    }

    @PostMapping("/api/admin/live/schedule/cancel")
    public ApiResponse<Map<String, Object>> cancelLiveSchedule() {
        dataStore.clearLiveSchedule();
        wsHandler.broadcast("live-schedule-cancelled", Map.of("timestamp", Instant.now().toString()));
        return ApiResponse.ok(Map.of("success", true, "message", "直播计划已取消"));
    }

    @PostMapping("/api/admin/live/setup-and-start")
    public ResponseEntity<ApiResponse<Map<String, Object>>> setupAndStart(@RequestBody Map<String, Object> body) {
        Boolean startNow = (Boolean) body.get("startNow");
        if (Boolean.TRUE.equals(startNow)) {
            String streamId = (String) body.get("streamId");
            Stream stream = streamId != null ? dataStore.getStream(streamId) :
                    dataStore.getAllStreams().stream().filter(Stream::isEnabled).findFirst().orElse(null);
            if (stream == null) {
                return ResponseEntity.badRequest().body(ApiResponse.badRequest("没有可用的直播流"));
            }
            dataStore.clearLiveSchedule();
            wsHandler.broadcast("live-status-changed", Map.of(
                    "status", "started", "streamUrl", stream.getUrl(),
                    "streamId", stream.getId(), "timestamp", Instant.now().toString()));
            return ResponseEntity.ok(ApiResponse.ok("直播已开始", Map.of(
                    "success", true, "isLive", true,
                    "streamUrl", stream.getUrl(), "streamId", stream.getId())));
        }
        return ResponseEntity.badRequest().body(ApiResponse.badRequest("startNow 必须为 true"));
    }

    // ==================== 票数管理 ====================

    @GetMapping("/api/admin/votes")
    public ApiResponse<Map<String, Object>> getAdminVotes() {
        VoteData v = dataStore.getVotes("stream-001");
        return ApiResponse.ok(Map.of("success", true, "data", Map.of(
                "leftVotes", v.getLeftVotes(), "rightVotes", v.getRightVotes(),
                "totalVotes", v.getTotalVotes(),
                "leftPercentage", v.getLeftPercentage(), "rightPercentage", v.getRightPercentage())));
    }

    @PutMapping("/api/admin/votes")
    public ApiResponse<Map<String, Object>> updateAdminVotes(@RequestBody Map<String, Object> body) {
        Number left = (Number) body.get("leftVotes");
        Number right = (Number) body.get("rightVotes");
        VoteData v = dataStore.updateVotes("stream-001", "set",
                left != null ? left.longValue() : 0,
                right != null ? right.longValue() : 0);
        wsHandler.broadcast("vote-updated", Map.of(
                "leftVotes", v.getLeftVotes(), "rightVotes", v.getRightVotes(),
                "totalVotes", v.getTotalVotes(),
                "leftPercentage", v.getLeftPercentage(), "rightPercentage", v.getRightPercentage()));
        return ApiResponse.ok(Map.of("success", true, "data", Map.of(
                "leftVotes", v.getLeftVotes(), "rightVotes", v.getRightVotes(),
                "totalVotes", v.getTotalVotes())));
    }

    @PostMapping("/api/admin/votes/reset")
    public ApiResponse<Map<String, Object>> resetAdminVotes() {
        dataStore.resetVotes("stream-001", 0, 0);
        wsHandler.broadcast("vote-updated", Map.of(
                "leftVotes", 0, "rightVotes", 0, "totalVotes", 0,
                "leftPercentage", 50, "rightPercentage", 50));
        return ApiResponse.ok(Map.of("success", true, "message", "票数已重置"));
    }

    // ==================== 统计 ====================

    @GetMapping("/api/admin/statistics/summary")
    public ApiResponse<Map<String, Object>> getStatisticsSummary() {
        Statistics stats = dataStore.getStatistics();
        return ApiResponse.ok(Map.of("success", true, "data", Map.of(
                "totalVotes", stats.getTotalVotes(),
                "totalUsers", stats.getTotalUsers(),
                "totalStreams", stats.getTotalStreams(),
                "totalLiveDays", stats.getTotalLiveDays())));
    }

    @GetMapping("/api/admin/statistics/daily")
    public ApiResponse<Map<String, Object>> getStatisticsDaily() {
        Statistics stats = dataStore.getStatistics();
        return ApiResponse.ok(Map.of("success", true, "data", stats.getDailyStats()));
    }
}
