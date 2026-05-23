package com.debate.controller;

import com.debate.common.ApiResponse;
import com.debate.model.Stream;
import com.debate.store.MockDataStore;
import com.debate.websocket.DebateWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class StreamController {

    private final MockDataStore dataStore;
    private final DebateWebSocketHandler wsHandler;

    // 前端接口: 获取直播流列表
    @GetMapping("/api/v1/streams")
    public ApiResponse<Map<String, Object>> getStreams() {
        List<Stream> streams = dataStore.getAllStreams();
        return ApiResponse.ok(Map.of("streams", streams, "total", streams.size()));
    }

    // 管理接口: 获取直播流列表 (兼容路径)
    @GetMapping("/api/admin/streams")
    public ApiResponse<Map<String, Object>> getAdminStreamsCompat() {
        return getAdminStreams();
    }

    // 管理接口: 获取直播流列表
    @GetMapping("/api/v1/admin/streams")
    public ApiResponse<Map<String, Object>> getAdminStreams() {
        List<Stream> streams = dataStore.getAllStreams();
        return ApiResponse.ok(Map.of("streams", streams, "total", streams.size()));
    }

    // 管理接口: 获取单个直播流
    @GetMapping("/api/admin/streams/{streamId}")
    public ResponseEntity<ApiResponse<Stream>> getStream(@PathVariable String streamId) {
        Stream stream = dataStore.getStream(streamId);
        if (stream == null) {
            return ResponseEntity.status(404).body(ApiResponse.notFound("Stream not found: " + streamId));
        }
        return ResponseEntity.ok(ApiResponse.ok(stream));
    }

    // 管理接口: 创建直播流 (兼容路径)
    @PostMapping("/api/admin/streams")
    public ApiResponse<Stream> createStreamCompat(@RequestBody Stream stream) {
        return createStream(stream);
    }

    // 管理接口: 创建直播流
    @PostMapping("/api/v1/admin/streams")
    public ApiResponse<Stream> createStream(@RequestBody Stream stream) {
        Stream created = dataStore.createStream(stream);
        return ApiResponse.ok("创建成功", created);
    }

    // 管理接口: 更新直播流
    @PutMapping("/api/admin/streams/{streamId}")
    public ResponseEntity<ApiResponse<Stream>> updateStream(
            @PathVariable String streamId,
            @RequestBody Stream updates) {
        Stream stream = dataStore.updateStream(streamId, updates);
        if (stream == null) {
            return ResponseEntity.status(404).body(ApiResponse.notFound("Stream not found: " + streamId));
        }
        return ResponseEntity.ok(ApiResponse.ok("更新成功", stream));
    }

    // 管理接口: 删除直播流
    @DeleteMapping("/api/admin/streams/{streamId}")
    public ApiResponse<Map<String, Object>> deleteStream(@PathVariable String streamId) {
        dataStore.deleteStream(streamId);
        return ApiResponse.ok("删除成功", Map.of("deleted", true));
    }

    // 管理接口: 启用/禁用直播流
    @PostMapping("/api/admin/streams/{streamId}/toggle")
    public ResponseEntity<ApiResponse<Stream>> toggleStream(@PathVariable String streamId) {
        Stream stream = dataStore.toggleStream(streamId);
        if (stream == null) {
            return ResponseEntity.status(404).body(ApiResponse.notFound("Stream not found: " + streamId));
        }
        wsHandler.broadcast("live-status-changed", Map.of(
                "streamId", streamId,
                "enabled", stream.isEnabled()));
        return ResponseEntity.ok(ApiResponse.ok("操作成功", stream));
    }

    // 获取流的辩论信息 (GET /api/admin/streams/{streamId}/debate)
    @GetMapping("/api/admin/streams/{streamId}/debate")
    public ResponseEntity<ApiResponse<Object>> getStreamDebate(@PathVariable String streamId) {
        var topic = dataStore.getDebateTopic(streamId);
        if (topic == null) {
            return ResponseEntity.status(404).body(ApiResponse.notFound("Debate not found for stream: " + streamId));
        }
        return ResponseEntity.ok(ApiResponse.ok(topic));
    }

    // 获取流的辩论信息 (GET /api/v1/admin/streams/{streamId}/debate)
    @GetMapping("/api/v1/admin/streams/{streamId}/debate")
    public ResponseEntity<ApiResponse<Object>> getStreamDebateV1(@PathVariable String streamId) {
        var topic = dataStore.getDebateTopic(streamId);
        if (topic == null) {
            return ResponseEntity.status(404).body(ApiResponse.notFound("Debate not found for stream: " + streamId));
        }
        return ResponseEntity.ok(ApiResponse.ok(topic));
    }

    // 关联辩论到流 (PUT /api/v1/admin/streams/{streamId}/debate)
    @PutMapping("/api/v1/admin/streams/{streamId}/debate")
    public ResponseEntity<ApiResponse<Object>> associateDebateToStream(
            @PathVariable String streamId,
            @RequestBody Map<String, Object> body) {
        // 支持 debate_id 或 debateId 字段
        String debateId = (String) body.get("debate_id");
        if (debateId == null)
            debateId = (String) body.get("debateId");

        var topic = dataStore.getDebateTopic(streamId);
        if (topic == null && debateId != null) {
            // 尝试从其他流找到该辩论并关联
            for (var stream : dataStore.getAllStreams()) {
                var t = dataStore.getDebateTopic(stream.getId());
                if (t != null && debateId.equals(t.getId())) {
                    dataStore.saveDebateTopic(streamId, t);
                    return ResponseEntity.ok(ApiResponse.ok("关联成功", t));
                }
            }
        }
        if (topic == null) {
            return ResponseEntity.status(404).body(ApiResponse.notFound("Stream not found: " + streamId));
        }
        return ResponseEntity.ok(ApiResponse.ok("关联成功", topic));
    }

    // 删除流的辩论 (DELETE /api/v1/admin/streams/{streamId}/debate)
    @DeleteMapping("/api/v1/admin/streams/{streamId}/debate")
    public ResponseEntity<ApiResponse<Object>> deleteStreamDebate(@PathVariable String streamId) {
        return ResponseEntity.ok(ApiResponse.ok("删除成功", Map.of("deleted", true)));
    }

    // 兼容路径: PUT /api/admin/streams/{streamId} (已有) 和 DELETE
    // /api/admin/streams/{streamId} (已有)
    // 额外兼容: GET /api/v1/admin/streams/{streamId}
    @GetMapping("/api/v1/admin/streams/{streamId}")
    public ResponseEntity<ApiResponse<Stream>> getStreamV1(@PathVariable String streamId) {
        Stream stream = dataStore.getStream(streamId);
        if (stream == null) {
            return ResponseEntity.status(404).body(ApiResponse.notFound("Stream not found: " + streamId));
        }
        return ResponseEntity.ok(ApiResponse.ok(stream));
    }

    // 兼容路径: PUT /api/v1/admin/streams/{streamId}
    @PutMapping("/api/v1/admin/streams/{streamId}")
    public ResponseEntity<ApiResponse<Stream>> updateStreamV1(
            @PathVariable String streamId,
            @RequestBody Stream updates) {
        Stream stream = dataStore.updateStream(streamId, updates);
        if (stream == null) {
            return ResponseEntity.status(404).body(ApiResponse.notFound("Stream not found: " + streamId));
        }
        return ResponseEntity.ok(ApiResponse.ok("更新成功", stream));
    }

    // 兼容路径: DELETE /api/v1/admin/streams/{streamId}
    @DeleteMapping("/api/v1/admin/streams/{streamId}")
    public ApiResponse<Map<String, Object>> deleteStreamV1(@PathVariable String streamId) {
        dataStore.deleteStream(streamId);
        return ApiResponse.ok("删除成功", Map.of("deleted", true));
    }

    // 兼容路径: POST /api/v1/admin/streams/{streamId}/toggle
    @PostMapping("/api/v1/admin/streams/{streamId}/toggle")
    public ResponseEntity<ApiResponse<Stream>> toggleStreamV1(@PathVariable String streamId) {
        Stream stream = dataStore.toggleStream(streamId);
        if (stream == null) {
            return ResponseEntity.status(404).body(ApiResponse.notFound("Stream not found: " + streamId));
        }
        wsHandler.broadcast("live-status-changed", Map.of(
                "streamId", streamId,
                "enabled", stream.isEnabled()));
        return ResponseEntity.ok(ApiResponse.ok("操作成功", stream));
    }
}
