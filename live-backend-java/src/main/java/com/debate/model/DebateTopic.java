package com.debate.model;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DebateTopic {
    private String id;
    private String streamId;
    private String title;
    private String leftSide;
    private String rightSide;
    private String description;
    private String createdAt;
}
