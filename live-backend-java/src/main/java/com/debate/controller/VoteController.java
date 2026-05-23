package com.debate.controller;

import com.debate.common.ApiResponse;
import com.debate.model.VoteData;
import com.debate.store.MockDataStore;
import com.debate.websocket.DebateWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class VoteController {

    private final MockDataStore dataStore;
    private final DebateWebSocketHandler wsHandler;

    // 获取票数统计
    @GetMapping("/api/v1/votes")
    public ResponseEntity<ApiResponse<Object>> getVotes(@RequestParam("stream_id") String streamId) {
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("stream_id required"));
        }
        VoteData votes = dataStore.getVotes(streamId);
        var topic = dataStore.getDebateTopic(streamId);
        var stream = dataStore.getStream(streamId);

        Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("streamId", streamId);
        data.put("leftVotes", votes.getLeftVotes());
        data.put("rightVotes", votes.getRightVotes());
        data.put("totalVotes", votes.getTotalVotes());
        data.put("leftPercentage", votes.getLeftPercentage());
        data.put("rightPercentage", votes.getRightPercentage());
        data.put("isLive", stream != null && stream.isLive());
        data.put("activeUsers", (int) (Math.random() * 500) + 100);
        data.put("debateTopic", topic);
        data.put("timestamp", Instant.now().toString());

        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    // 兼容路径：/api/votes（不带 v1）
    @GetMapping("/api/votes")
    public ResponseEntity<ApiResponse<Object>> getVotesCompat(@RequestParam("stream_id") String streamId) {
        return getVotes(streamId);
    }

    // 用户投票（前端兼容路径 - 非v1版本）
    @PostMapping("/api/user-vote")
    public ResponseEntity<ApiResponse<Object>> userVoteCompat(@RequestBody Map<String, Object> body) {
        return userVote(body);
    }

    // 用户投票
    @PostMapping("/api/v1/user-vote")
    public ResponseEntity<ApiResponse<Object>> userVote(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        Map<String, Object> request = (Map<String, Object>) body.get("request");
        if (request == null) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("body -> request: Field required"));
        }

        String streamId = (String) request.getOrDefault("streamId", request.get("stream_id"));
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("streamId required"));
        }

        Number leftNum = (Number) request.get("leftVotes");
        Number rightNum = (Number) request.get("rightVotes");
        if (leftNum == null || rightNum == null) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("leftVotes and rightVotes required"));
        }

        int leftVotes = leftNum.intValue();
        int rightVotes = rightNum.intValue();

        if (leftVotes + rightVotes != 100) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("leftVotes + rightVotes must equal 100"));
        }

        VoteData votes = dataStore.userVote(streamId, leftVotes / 10, rightVotes / 10);

        // 广播 WebSocket 事件
        wsHandler.broadcast("votes-updated", Map.of(
                "streamId", streamId,
                "leftVotes", votes.getLeftVotes(),
                "rightVotes", votes.getRightVotes(),
                "totalVotes", votes.getTotalVotes(),
                "leftPercentage", votes.getLeftPercentage(),
                "rightPercentage", votes.getRightPercentage(),
                "timestamp", Instant.now().toString()));

        return ResponseEntity.ok(ApiResponse.ok("投票成功", Map.of(
                "message", "投票成功",
                "leftVotes", votes.getLeftVotes(),
                "rightVotes", votes.getRightVotes(),
                "totalVotes", votes.getTotalVotes(),
                "leftPercentage", votes.getLeftPercentage(),
                "rightPercentage", votes.getRightPercentage())));
    }

    // 获取用户投票历史
    @GetMapping("/api/v1/user-votes")
    public ResponseEntity<ApiResponse<Object>> getUserVotes(
            @RequestParam("stream_id") String streamId,
            @RequestParam(value = "user_id", required = false) String userId) {
        VoteData votes = dataStore.getVotes(streamId);
        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "userId", userId != null ? userId : "anonymous",
                "streamId", streamId,
                "votes", votes.getHistory(),
                "totalVotes", votes.getHistory().size())));
    }

    // 后台更新票数
    @PostMapping("/api/v1/admin/live/update-votes")
    public ResponseEntity<ApiResponse<Object>> updateVotes(@RequestBody Map<String, Object> body) {
        String streamId = (String) body.get("streamId");
        if (streamId == null) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("streamId required"));
        }

        String action = (String) body.getOrDefault("action", "set");
        Number leftNum = (Number) body.getOrDefault("leftVotes", 0);
        Number rightNum = (Number) body.getOrDefault("rightVotes", 0);

        VoteData votes = dataStore.updateVotes(streamId, action, leftNum.longValue(), rightNum.longValue());

        wsHandler.broadcast("votes-updated", Map.of(
                "streamId", streamId,
                "leftVotes", votes.getLeftVotes(),
                "rightVotes", votes.getRightVotes(),
                "totalVotes", votes.getTotalVotes(),
                "leftPercentage", votes.getLeftPercentage(),
                "rightPercentage", votes.getRightPercentage(),
                "timestamp", Instant.now().toString()));

        return ResponseEntity.ok(ApiResponse.ok("更新成功", votes));
    }

    // 重置票数
    @PostMapping("/api/v1/admin/live/reset-votes")
    public ResponseEntity<ApiResponse<Object>> resetVotes(@RequestBody Map<String, Object> body) {
        String streamId = (String) body.get("streamId");
        if (streamId == null) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("streamId required"));
        }

        Number leftNum = (Number) body.getOrDefault("leftVotes", 0);
        Number rightNum = (Number) body.getOrDefault("rightVotes", 0);

        VoteData votes = dataStore.resetVotes(streamId, leftNum.longValue(), rightNum.longValue());

        wsHandler.broadcast("votes-updated", Map.of(
                "streamId", streamId,
                "leftVotes", votes.getLeftVotes(),
                "rightVotes", votes.getRightVotes(),
                "totalVotes", votes.getTotalVotes(),
                "leftPercentage", votes.getLeftPercentage(),
                "rightPercentage", votes.getRightPercentage(),
                "timestamp", Instant.now().toString()));

        return ResponseEntity.ok(ApiResponse.ok("重置成功", votes));
    }

    // 获取投票统计
    @GetMapping("/api/admin/votes/statistics")
    public ApiResponse<Object> getVoteStatistics(
            @RequestParam(value = "timeRange", defaultValue = "day") String timeRange,
            @RequestParam(value = "stream_id", required = false) String streamId) {
        String sid = streamId != null ? streamId : "stream-001";
        VoteData votes = dataStore.getVotes(sid);
        return ApiResponse.ok(Map.of(
                "timeRange", timeRange,
                "streamId", sid,
                "totalVotes", votes.getTotalVotes(),
                "leftVotes", votes.getLeftVotes(),
                "rightVotes", votes.getRightVotes(),
                "leftPercentage", votes.getLeftPercentage(),
                "rightPercentage", votes.getRightPercentage()));
    }
}
