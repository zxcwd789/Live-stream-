package com.debate.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DebateSettings {
    private String id;
    private String title;
    private String description;
    private String leftPosition;
    private String rightPosition;
    private String createdAt;
    private String updatedAt;
}
