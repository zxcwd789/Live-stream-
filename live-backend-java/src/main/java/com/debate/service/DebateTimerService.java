package com.debate.service;

import com.debate.model.DebateFlow;
import com.debate.store.MockDataStore;
import com.debate.websocket.DebateWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class DebateTimerService {

    private final MockDataStore dataStore;
    private final DebateWebSocketHandler wsHandler;
    private final Map<String, Boolean> activeTimers = new ConcurrentHashMap<>();

    public void startTimer(String streamId) {
        activeTimers.put(streamId, true);
        log.info("✅ 启动辩论计时器: {}", streamId);
    }

    public void stopTimer(String streamId) {
        activeTimers.remove(streamId);
        log.info("🛑 停止辩论计时器: {}", streamId);
    }

    @Scheduled(fixedRate = 1000) // 每秒执行一次
    public void tick() {
        for (String streamId : activeTimers.keySet()) {
            DebateFlow flow = dataStore.getDebateFlow(streamId);
            if (flow == null) {
                continue;
            }

            DebateFlow.FlowState state = flow.getState();
            if (!state.isRunning() || state.getTimeRemaining() <= 0) {
                continue;
            }

            // 减少时间
            state.setTimeRemaining(state.getTimeRemaining() - 1);

            // 广播更新
            DebateFlow.FlowSegment currentSegment = null;
            if (state.getCurrentSegmentIndex() < flow.getFlow().size()) {
                currentSegment = flow.getFlow().get(state.getCurrentSegmentIndex());
            }

            wsHandler.broadcast("debate-flow-updated", Map.of(
                    "streamId", streamId,
                    "currentSegmentIndex", state.getCurrentSegmentIndex(),
                    "currentSegment", currentSegment != null ? currentSegment : Map.of(),
                    "timeRemaining", state.getTimeRemaining(),
                    "isRunning", state.isRunning(),
                    "timestamp", Instant.now().toString()));

            // 时间到了，自动跳到下一个环节
            if (state.getTimeRemaining() == 0) {
                if (state.getCurrentSegmentIndex() < flow.getFlow().size() - 1) {
                    state.setCurrentSegmentIndex(state.getCurrentSegmentIndex() + 1);
                    state.setTimeRemaining(flow.getFlow().get(state.getCurrentSegmentIndex()).getDuration());
                    log.info("⏭️  自动切换到下一环节: {} - {}", streamId, state.getCurrentSegmentIndex());
                } else {
                    state.setRunning(false);
                    stopTimer(streamId);
                    log.info("✅ 辩论流程结束: {}", streamId);
                }
            }
        }
    }
}
