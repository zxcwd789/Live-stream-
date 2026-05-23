package com.debate.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Statistics {
    private long totalVotes;
    private int totalUsers;
    private int totalStreams;
    private int totalLiveDays;

    @Builder.Default
    private List<Map<String, Object>> dailyStats = new ArrayList<>();
}
