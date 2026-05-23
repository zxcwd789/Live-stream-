package com.debate.controller;

import com.debate.common.ApiResponse;
import com.debate.model.DebateFlow;
import com.debate.service.DebateTimerService;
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
public class DebateFlowController {

    private final MockDataStore dataStore;
    private final DebateWebSocketHandler wsHandler;
    private final DebateTimerService timerService;

    // 获取辩论流程配置
    @GetMapping("/api/admin/debate-flow")
    public ResponseEntity<ApiResponse<DebateFlow>> getDebateFlow(
            @RequestParam("stream_id") String streamId) {
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("stream_id required"));
        }
        DebateFlow flow = dataStore.getDebateFlow(streamId);
        return ResponseEntity.ok(ApiResponse.ok(flow));
    }

    // 保存辩论流程配置
    @PostMapping("/api/admin/debate-flow")
    public ResponseEntity<ApiResponse<Map<String, Object>>> saveDebateFlow(
            @RequestBody Map<String, Object> body) {
        // 兼容 streamId 和 stream_id 两种字段名
        String streamId = (String) body.get("streamId");
        if (streamId == null)
            streamId = (String) body.get("stream_id");
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("streamId required"));
        }

        // 兼容 flow 和 segments 两种字段名
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> flowRaw = (List<Map<String, Object>>) body.get("flow");
        if (flowRaw == null) {
            flowRaw = (List<Map<String, Object>>) body.get("segments");
        }
        if (flowRaw == null) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("flow required"));
        }

        List<DebateFlow.FlowSegment> segments = flowRaw.stream().map(s -> new DebateFlow.FlowSegment(
                ((Number) s.getOrDefault("order", s.getOrDefault("index", 1))).intValue(),
                (String) s.getOrDefault("name", s.getOrDefault("label", "")),
                ((Number) s.getOrDefault("duration", s.getOrDefault("time", 60))).intValue(),
                (String) s.getOrDefault("side", "both"))).toList();

        DebateFlow saved = dataStore.saveDebateFlow(streamId, segments);

        wsHandler.broadcast("debate-flow-updated", Map.of(
                "streamId", streamId,
                "flow", saved.getFlow(),
                "timestamp", Instant.now().toString()));

        return ResponseEntity.ok(ApiResponse.ok("保存成功", Map.of(
                "message", "保存成功",
                "streamId", streamId,
                "flow", saved.getFlow())));
    }

    // 流程控制命令
    @PostMapping("/api/admin/debate-flow/control")
    public ResponseEntity<ApiResponse<Map<String, Object>>> controlDebateFlow(
            @RequestBody Map<String, Object> body) {
        String streamId = (String) body.get("streamId");
        if (streamId == null)
            streamId = (String) body.get("stream_id");
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("streamId required"));
        }

        String action = (String) body.get("action");
        if (action == null || action.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("action required"));
        }

        Integer segmentIndex = body.get("segmentIndex") != null
                ? ((Number) body.get("segmentIndex")).intValue()
                : null;

        DebateFlow flow = dataStore.updateDebateFlowState(streamId, action, segmentIndex);
        if (flow == null) {
            return ResponseEntity.status(404)
                    .body(ApiResponse.notFound("Debate flow not found for stream: " + streamId));
        }

        // 管理计时器
        switch (action) {
            case "start", "resume" -> timerService.startTimer(streamId);
            case "pause", "reset" -> timerService.stopTimer(streamId);
        }

        DebateFlow.FlowState state = flow.getState();
        DebateFlow.FlowSegment currentSegment = null;
        if (state.getCurrentSegmentIndex() < flow.getFlow().size()) {
            currentSegment = flow.getFlow().get(state.getCurrentSegmentIndex());
        }

        Map<String, Object> responseData = new java.util.LinkedHashMap<>();
        responseData.put("message", getActionMessage(action));
        responseData.put("action", action);
        responseData.put("currentSegmentIndex", state.getCurrentSegmentIndex());
        responseData.put("currentSegment", currentSegment);
        responseData.put("timeRemaining", state.getTimeRemaining());
        responseData.put("isRunning", state.isRunning());

        return ResponseEntity.ok(ApiResponse.ok(responseData));
    }

    private String getActionMessage(String action) {
        return switch (action) {
            case "start" -> "流程已启动";
            case "pause" -> "流程已暂停";
            case "resume" -> "流程已继续";
            case "reset" -> "流程已重置";
            case "next" -> "已切换到下一环节";
            case "prev" -> "已切换到上一环节";
            default -> "操作成功";
        };
    }
}
