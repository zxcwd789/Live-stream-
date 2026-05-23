package com.debate.model;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.List;
import java.util.ArrayList;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VoteData {
    private long leftVotes;
    private long rightVotes;
    private long totalVotes;
    private int leftPercentage;
    private int rightPercentage;

    @Builder.Default
    private List<VoteHistory> history = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VoteHistory {
        private long leftVotes;
        private long rightVotes;
        private String timestamp;
    }

    public void recalcPercentages() {
        long total = leftVotes + rightVotes;
        if (total > 0) {
            this.leftPercentage = (int) Math.round((leftVotes * 100.0) / total);
            this.rightPercentage = 100 - this.leftPercentage;
        } else {
            this.leftPercentage = 50;
            this.rightPercentage = 50;
        }
    }
}
