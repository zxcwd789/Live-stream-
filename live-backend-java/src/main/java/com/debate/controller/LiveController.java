package com.debate.controller;

import com.debate.common.ApiResponse;
import com.debate.model.Stream;
import com.debate.model.VoteData;
import com.debate.model.DebateTopic;
import com.debate.store.MockDataStore;
import com.debate.websocket.DebateWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class LiveController {

    private final MockDataStore dataStore;
    private final DebateWebSocketHandler wsHandler;

    // 获取 Dashboard 数据（前端和管理端都用）
    @GetMapping("/api/admin/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard(
            @RequestParam("stream_id") String streamId) {
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("stream_id required"));
        }
        return ResponseEntity.ok(ApiResponse.ok(buildDashboard(streamId)));
    }

    @GetMapping("/api/v1/admin/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboardV1(
            @RequestParam("stream_id") String streamId) {
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("stream_id required"));
        }
        return ResponseEntity.ok(ApiResponse.ok(buildDashboard(streamId)));
    }

    private Map<String, Object> buildDashboard(String streamId) {
        VoteData votes = dataStore.getVotes(streamId);
        DebateTopic topic = dataStore.getDebateTopic(streamId);
        Stream stream = dataStore.getStream(streamId);
        var judges = dataStore.getJudges(streamId);
        var flow = dataStore.getDebateFlow(streamId);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("streamId", streamId);
        data.put("isLive", stream != null && stream.isLive());
        data.put("activeUsers", (int) (Math.random() * 500) + 100);
        data.put("leftVotes", votes.getLeftVotes());
        data.put("rightVotes", votes.getRightVotes());
        data.put("totalVotes", votes.getTotalVotes());
        data.put("leftPercentage", votes.getLeftPercentage());
        data.put("rightPercentage", votes.getRightPercentage());
        data.put("debateTopic", topic);
        data.put("judges", judges);
        data.put("debateFlow", flow);
        data.put("timestamp", Instant.now().toString());
        return data;
    }

    // 开始直播
    @PostMapping("/api/v1/admin/live/start")
    public ResponseEntity<ApiResponse<Map<String, Object>>> startLive(@RequestBody Map<String, Object> body) {
        String streamId = (String) body.get("streamId");
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("streamId required"));
        }

        Stream stream = dataStore.getStream(streamId);
        if (stream == null) {
            return ResponseEntity.status(404).body(ApiResponse.notFound("Stream not found: " + streamId));
        }

        Stream updates = new Stream();
        updates.setName(stream.getName());
        updates.setType(stream.getType());
        updates.setUrl(stream.getUrl());
        updates.setEnabled(stream.isEnabled());
        updates.setLive(true);
        dataStore.updateStream(streamId, updates);

        String startTime = Instant.now().toString();
        wsHandler.broadcast("live-status-updated", Map.of(
                "streamId", streamId,
                "isLive", true,
                "startTime", startTime,
                "timestamp", Instant.now().toString()));

        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "isLive", true,
                "startTime", startTime)));
    }

    // 停止直播
    @PostMapping("/api/v1/admin/live/stop")
    public ResponseEntity<ApiResponse<Map<String, Object>>> stopLive(@RequestBody Map<String, Object> body) {
        String streamId = (String) body.get("streamId");
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("streamId required"));
        }

        Stream stream = dataStore.getStream(streamId);
        if (stream != null) {
            Stream updates = new Stream();
            updates.setName(stream.getName());
            updates.setType(stream.getType());
            updates.setUrl(stream.getUrl());
            updates.setEnabled(stream.isEnabled());
            updates.setLive(false);
            dataStore.updateStream(streamId, updates);
        }

        wsHandler.broadcast("live-status-updated", Map.of(
                "streamId", streamId,
                "isLive", false,
                "timestamp", Instant.now().toString()));

        return ResponseEntity.ok(ApiResponse.ok(Map.of("isLive", false)));
    }

    // 获取直播状态
    @GetMapping("/api/admin/live/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLiveStatus(
            @RequestParam(value = "stream_id", required = false) String streamId) {
        Stream stream = streamId != null ? dataStore.getStream(streamId) : null;
        VoteData votes = streamId != null ? dataStore.getVotes(streamId) : null;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("streamId", streamId);
        data.put("isLive", stream != null && stream.isLive());
        data.put("activeUsers", (int) (Math.random() * 500) + 100);
        data.put("totalVotes", votes != null ? votes.getTotalVotes() : 0);
        data.put("timestamp", Instant.now().toString());

        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    // 获取观看人数
    @GetMapping("/api/v1/admin/live/viewers")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getViewers(
            @RequestParam(value = "stream_id", required = false) String streamId) {
        int viewers = (int) (Math.random() * 500) + 100;
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("streamId", streamId != null ? streamId : "");
        result.put("viewers", viewers);
        result.put("timestamp", Instant.now().toString());
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    // 广播观看人数
    @GetMapping("/api/v1/admin/live/broadcast-viewers")
    public ApiResponse<Map<String, Object>> broadcastViewers() {
        int viewers = (int) (Math.random() * 500) + 100;
        wsHandler.broadcast("viewers-updated", Map.of("viewers", viewers));
        return ApiResponse.ok(Map.of("viewers", viewers, "broadcasted", true));
    }

    // 用户直播控制（前端调用）
    @PostMapping("/api/live/control")
    public ResponseEntity<ApiResponse<Map<String, Object>>> liveControl(@RequestBody Map<String, Object> body) {
        String action = (String) body.get("action");
        String streamId = (String) body.get("streamId");

        if ("start".equals(action)) {
            Stream stream = streamId != null ? dataStore.getStream(streamId) : null;
            if (stream == null) {
                // 找第一个启用的流
                stream = dataStore.getAllStreams().stream()
                        .filter(Stream::isEnabled)
                        .findFirst()
                        .orElse(null);
            }
            if (stream == null) {
                return ResponseEntity.badRequest().body(ApiResponse.badRequest("没有可用的直播流"));
            }

            Stream updates = new Stream();
            updates.setName(stream.getName());
            updates.setType(stream.getType());
            updates.setUrl(stream.getUrl());
            updates.setEnabled(stream.isEnabled());
            updates.setLive(true);
            dataStore.updateStream(stream.getId(), updates);

            wsHandler.broadcast("live-status-changed", Map.of(
                    "status", "started",
                    "streamUrl", stream.getUrl(),
                    "streamId", stream.getId()));

            return ResponseEntity.ok(ApiResponse.ok("直播已开始", Map.of(
                    "status", "started",
                    "streamUrl", stream.getUrl(),
                    "streamId", stream.getId(),
                    "streamName", stream.getName())));
        } else if ("stop".equals(action)) {
            if (streamId != null) {
                Stream stream = dataStore.getStream(streamId);
                if (stream != null) {
                    Stream updates = new Stream();
                    updates.setName(stream.getName());
                    updates.setType(stream.getType());
                    updates.setUrl(stream.getUrl());
                    updates.setEnabled(stream.isEnabled());
                    updates.setLive(false);
                    dataStore.updateStream(streamId, updates);
                }
            }
            wsHandler.broadcast("live-status-changed", Map.of("status", "stopped"));
            return ResponseEntity.ok(ApiResponse.ok("直播已停止", Map.of("status", "stopped")));
        }

        return ResponseEntity.badRequest().body(ApiResponse.badRequest("无效的操作"));
    }
}
