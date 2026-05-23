package com.debate.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
    private String id;
    private String nickname;
    private String avatar;
    private String status;
    private String joinTime;
    private Map<String, Object> statistics;
}
