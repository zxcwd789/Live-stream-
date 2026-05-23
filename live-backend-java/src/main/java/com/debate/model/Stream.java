package com.debate.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Stream {
    private String id;
    private String name;
    private String type;
    private String url;
    private boolean enabled;
    // 字段名不带 is 前缀，避免 Lombok @Data + @Builder 的 boolean 命名冲突
    private boolean live;
    private String createdAt;
    private String updatedAt;
}
