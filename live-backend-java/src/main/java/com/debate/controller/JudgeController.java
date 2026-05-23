package com.debate.controller;

import com.debate.common.ApiResponse;
import com.debate.model.Judge;
import com.debate.store.MockDataStore;
import com.debate.websocket.DebateWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class JudgeController {

    private final MockDataStore dataStore;
    private final DebateWebSocketHandler wsHandler;

    // 获取评委配置
    @GetMapping("/api/admin/judges")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getJudges(
            @RequestParam("stream_id") String streamId) {
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("stream_id required"));
        }
        List<Judge> judges = dataStore.getJudges(streamId);
        return ResponseEntity.ok(ApiResponse.ok(Map.of("streamId", streamId, "judges", judges)));
    }

    // 保存评委配置
    @PostMapping("/api/admin/judges")
    public ResponseEntity<ApiResponse<Map<String, Object>>> saveJudges(
            @RequestBody Map<String, Object> body) {
        String streamId = (String) body.get("streamId");
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("streamId required"));
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> judgesRaw = (List<Map<String, Object>>) body.get("judges");
        if (judgesRaw == null) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("judges required"));
        }

        List<Judge> judges = judgesRaw.stream().map(j -> Judge.builder()
                .id((String) j.getOrDefault("id", ""))
                .name((String) j.getOrDefault("name", ""))
                .role((String) j.getOrDefault("role", "嘉宾评委"))
                .avatar((String) j.getOrDefault("avatar", ""))
                .leftVotes(((Number) j.getOrDefault("leftVotes", 50)).intValue())
                .rightVotes(((Number) j.getOrDefault("rightVotes", 50)).intValue())
                .build()).collect(java.util.stream.Collectors.toList());

        List<Judge> saved = dataStore.saveJudges(streamId, judges);

        // 广播评委更新
        wsHandler.broadcast("judges-updated", Map.of(
                "streamId", streamId,
                "judges", saved,
                "timestamp", Instant.now().toString()));

        return ResponseEntity.ok(ApiResponse.ok("保存成功", Map.of(
                "message", "保存成功",
                "streamId", streamId,
                "judges", saved)));
    }
}
