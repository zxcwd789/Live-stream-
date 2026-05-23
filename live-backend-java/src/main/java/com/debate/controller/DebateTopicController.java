package com.debate.controller;

import com.debate.common.ApiResponse;
import com.debate.model.DebateTopic;
import com.debate.store.MockDataStore;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class DebateTopicController {

    private final MockDataStore dataStore;

    // 获取辩论主题 (前端兼容路径)
    @GetMapping("/api/debate-topic")
    public ResponseEntity<ApiResponse<DebateTopic>> getDebateTopicCompat(
            @RequestParam(value = "stream_id", required = false) String streamId) {
        String sid = streamId != null ? streamId : "stream-001";
        return getDebateTopic(sid);
    }

    // 获取辩论主题 (前端)
    @GetMapping("/api/v1/debate-topic")
    public ResponseEntity<ApiResponse<DebateTopic>> getDebateTopic(
            @RequestParam("stream_id") String streamId) {
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("stream_id required"));
        }
        DebateTopic topic = dataStore.getDebateTopic(streamId);
        if (topic == null) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.notFound("Debate topic not found for stream: " + streamId));
        }
        return ResponseEntity.ok(ApiResponse.ok(topic));
    }

    // 创建辩论
    @PostMapping("/api/v1/admin/debates")
    public ResponseEntity<ApiResponse<DebateTopic>> createDebate(@RequestBody Map<String, Object> body) {
        String streamId = (String) body.get("streamId");
        if (streamId == null)
            streamId = (String) body.get("stream_id");
        if (streamId == null) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("streamId required"));
        }

        DebateTopic topic = DebateTopic.builder()
                .id(UUID.randomUUID().toString())
                .streamId(streamId)
                .title((String) body.getOrDefault("title", ""))
                .leftSide((String) body.getOrDefault("leftSide", ""))
                .rightSide((String) body.getOrDefault("rightSide", ""))
                .description((String) body.getOrDefault("description", ""))
                .createdAt(Instant.now().toString())
                .build();

        dataStore.saveDebateTopic(streamId, topic);
        return ResponseEntity.ok(ApiResponse.ok("创建成功", topic));
    }

    // 更新辩论
    @PutMapping("/api/v1/admin/debates/{debateId}")
    public ResponseEntity<ApiResponse<DebateTopic>> updateDebate(
            @PathVariable String debateId,
            @RequestBody Map<String, Object> body) {
        String streamId = (String) body.get("streamId");
        if (streamId == null)
            streamId = (String) body.get("stream_id");

        DebateTopic existing = streamId != null ? dataStore.getDebateTopic(streamId) : null;
        if (existing == null) {
            // 找不到就新建
            existing = DebateTopic.builder()
                    .id(debateId)
                    .streamId(streamId != null ? streamId : "stream-001")
                    .createdAt(Instant.now().toString())
                    .build();
        }

        if (body.containsKey("title"))
            existing.setTitle((String) body.get("title"));
        if (body.containsKey("leftSide"))
            existing.setLeftSide((String) body.get("leftSide"));
        if (body.containsKey("rightSide"))
            existing.setRightSide((String) body.get("rightSide"));
        if (body.containsKey("description"))
            existing.setDescription((String) body.get("description"));

        if (streamId != null)
            dataStore.saveDebateTopic(streamId, existing);
        return ResponseEntity.ok(ApiResponse.ok("更新成功", existing));
    }

    // 获取辩论详情
    @GetMapping("/api/v1/admin/debates/{debateId}")
    public ResponseEntity<ApiResponse<DebateTopic>> getDebateById(@PathVariable String debateId) {
        // 遍历所有流查找匹配的辩论
        for (var stream : dataStore.getAllStreams()) {
            DebateTopic topic = dataStore.getDebateTopic(stream.getId());
            if (topic != null && debateId.equals(topic.getId())) {
                return ResponseEntity.ok(ApiResponse.ok(topic));
            }
        }
        return ResponseEntity.status(404).body(ApiResponse.notFound("Debate not found: " + debateId));
    }
}
