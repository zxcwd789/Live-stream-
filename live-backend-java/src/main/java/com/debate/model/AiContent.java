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
public class AiContent {
    private String id;
    private String streamId;
    private String speaker;
    private String text;
    private String content;
    private String position;
    private double confidence;
    private int likes;
    private String timestamp;

    @Builder.Default
    private List<Comment> comments = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Comment {
        private String id;
        private String userId;
        private String text;
        private String timestamp;
    }
}
