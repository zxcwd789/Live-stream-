package com.debate.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LiveSchedule {
    private boolean isScheduled;
    private String scheduledStartTime;
    private String scheduledEndTime;
    private String streamId;
}
