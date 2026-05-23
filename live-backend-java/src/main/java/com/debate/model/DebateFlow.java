package com.debate.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DebateFlow {

    @Builder.Default
    private List<FlowSegment> flow = new ArrayList<>();

    @Builder.Default
    private FlowState state = new FlowState();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FlowSegment {
        private int order;
        private String name;
        private int duration;
        private String side;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FlowState {
        @Builder.Default
        private int currentSegmentIndex = 0;

        @Builder.Default
        private int timeRemaining = 0;

        // 字段名不带 is 前缀，避免 Lombok @Data + @Builder 的 boolean 命名冲突
        @Builder.Default
        private boolean running = false;

        private Long startTime;
    }
}
