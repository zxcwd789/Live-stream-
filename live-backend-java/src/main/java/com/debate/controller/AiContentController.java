package com.debate.controller;

import com.debate.common.ApiResponse;
import com.debate.model.AiContent;
import com.debate.store.MockDataStore;
import com.debate.websocket.DebateWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class AiContentController {

    private final MockDataStore dataStore;
    private final DebateWebSocketHandler wsHandler;

    // 获取AI内容列表（前端兼容路径）
    @GetMapping("/api/ai-content")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAiContentCompat(
            @RequestParam(value = "stream_id", required = false) String streamId) {
        String sid = streamId != null ? streamId : "stream-001";
        List<AiContent> all = dataStore.getAiContents(sid);
        return ResponseEntity.ok(ApiResponse.ok(Map.of("streamId", sid, "contents", all)));
    }

    // 添加评论（前端兼容路径）
    @PostMapping("/api/comment")
    public ResponseEntity<ApiResponse<Map<String, Object>>> addComment(@RequestBody Map<String, Object> body) {
        String contentId = (String) body.get("contentId");
        String text = (String) body.get("text");
        String user = (String) body.getOrDefault("user", "匿名用户");
        if (contentId == null || text == null || text.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("缺少必要参数: contentId 和 text"));
        }
        for (var stream : dataStore.getAllStreams()) {
            for (AiContent content : dataStore.getAiContents(stream.getId())) {
                if (contentId.equals(content.getId())) {
                    AiContent.Comment comment = new AiContent.Comment(
                            UUID.randomUUID().toString(), user, text.trim(), Instant.now().toString());
                    content.getComments().add(comment);
                    return ResponseEntity.ok(ApiResponse.ok(Map.of(
                            "id", comment.getId(), "user", user, "text", text.trim(),
                            "time", "刚刚", "likes", 0)));
                }
            }
        }
        return ResponseEntity.status(404).body(ApiResponse.notFound("内容不存在"));
    }

    // 删除评论（前端兼容路径）
    @DeleteMapping("/api/comment/{commentId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteComment(
            @PathVariable String commentId,
            @RequestBody Map<String, Object> body) {
        String contentId = (String) body.get("contentId");
        if (contentId == null) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("缺少 contentId"));
        }
        for (var stream : dataStore.getAllStreams()) {
            for (AiContent content : dataStore.getAiContents(stream.getId())) {
                if (contentId.equals(content.getId())) {
                    boolean removed = content.getComments().removeIf(c -> commentId.equals(c.getId()));
                    if (removed) {
                        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                                "message", "评论删除成功", "deleted", true)));
                    }
                    return ResponseEntity.status(404).body(ApiResponse.notFound("评论不存在"));
                }
            }
        }
        return ResponseEntity.status(404).body(ApiResponse.notFound("内容不存在"));
    }

    // 点赞（前端兼容路径）
    @PostMapping("/api/like")
    public ResponseEntity<ApiResponse<Map<String, Object>>> likeContent(@RequestBody Map<String, Object> body) {
        String contentId = (String) body.get("contentId");
        String commentId = (String) body.get("commentId");
        if (contentId == null) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("缺少 contentId"));
        }
        for (var stream : dataStore.getAllStreams()) {
            for (AiContent content : dataStore.getAiContents(stream.getId())) {
                if (contentId.equals(content.getId())) {
                    if (commentId != null) {
                        for (AiContent.Comment c : content.getComments()) {
                            // Comment doesn't have likes field in model, so we skip
                        }
                    }
                    content.setLikes(content.getLikes() + 1);
                    return ResponseEntity.ok(ApiResponse.ok(Map.of("likes", content.getLikes())));
                }
            }
        }
        return ResponseEntity.status(404).body(ApiResponse.notFound("内容不存在"));
    }

    // 获取AI内容列表（前端）
    @GetMapping("/api/v1/ai-content")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAiContent(
            @RequestParam("stream_id") String streamId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        if (streamId == null || streamId.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("stream_id required"));
        }

        List<AiContent> all = dataStore.getAiContents(streamId);
        int total = all.size();
        int start = (page - 1) * limit;
        int end = Math.min(start + limit, total);
        List<AiContent> paged = start < total ? all.subList(start, end) : List.of();

        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "streamId", streamId,
                "contents", paged,
                "total", total,
                "page", page,
                "pageSize", limit)));
    }

    // 获取AI内容列表（管理端）
    @GetMapping("/api/v1/admin/ai-content/list")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAdminAiContentList(
            @RequestParam(value = "stream_id", required = false) String streamId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        String sid = streamId != null ? streamId : "stream-001";
        List<AiContent> all = dataStore.getAiContents(sid);
        int total = all.size();
        int start = (page - 1) * limit;
        int end = Math.min(start + limit, total);
        List<AiContent> paged = start < total ? all.subList(start, end) : List.of();

        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "total", total,
                "page", page,
                "items", paged)));
    }

    // 点赞AI内容
    @PostMapping("/api/v1/ai-content/{contentId}/like")
    public ResponseEntity<ApiResponse<Map<String, Object>>> likeContent(
            @PathVariable String contentId,
            @RequestBody(required = false) Map<String, Object> body) {
        // 找到内容并增加点赞
        for (var stream : dataStore.getAllStreams()) {
            List<AiContent> contents = dataStore.getAiContents(stream.getId());
            for (AiContent content : contents) {
                if (contentId.equals(content.getId())) {
                    content.setLikes(content.getLikes() + 1);
                    return ResponseEntity.ok(ApiResponse.ok(Map.of(
                            "contentId", contentId,
                            "likes", content.getLikes())));
                }
            }
        }
        return ResponseEntity.status(404).body(ApiResponse.notFound("Content not found: " + contentId));
    }

    // 评论AI内容
    @PostMapping("/api/v1/ai-content/{contentId}/comment")
    public ResponseEntity<ApiResponse<Map<String, Object>>> commentContent(
            @PathVariable String contentId,
            @RequestBody Map<String, Object> body) {
        String text = (String) body.getOrDefault("text", "");
        String userId = (String) body.getOrDefault("userId", "anonymous");

        AiContent.Comment comment = new AiContent.Comment(
                UUID.randomUUID().toString(),
                userId,
                text,
                Instant.now().toString());

        for (var stream : dataStore.getAllStreams()) {
            List<AiContent> contents = dataStore.getAiContents(stream.getId());
            for (AiContent content : contents) {
                if (contentId.equals(content.getId())) {
                    content.getComments().add(comment);
                    return ResponseEntity.ok(ApiResponse.ok(Map.of(
                            "contentId", contentId,
                            "comment", comment)));
                }
            }
        }
        return ResponseEntity.status(404).body(ApiResponse.notFound("Content not found: " + contentId));
    }

    // 删除AI内容（管理端）
    @DeleteMapping("/api/admin/ai/content/{contentId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteContent(@PathVariable String contentId) {
        for (var stream : dataStore.getAllStreams()) {
            List<AiContent> contents = dataStore.getAiContents(stream.getId());
            boolean removed = contents.removeIf(c -> contentId.equals(c.getId()));
            if (removed) {
                return ResponseEntity.ok(ApiResponse.ok(Map.of("deleted", true, "contentId", contentId)));
            }
        }
        return ResponseEntity.status(404).body(ApiResponse.notFound("Content not found: " + contentId));
    }

    // 获取AI内容列表（管理端兼容路径）
    @GetMapping("/api/admin/ai-content")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAdminAiContent(
            @RequestParam(value = "stream_id", required = false) String streamId) {
        String sid = streamId != null ? streamId : "stream-001";
        List<AiContent> all = dataStore.getAiContents(sid);
        return ResponseEntity.ok(ApiResponse.ok(Map.of("streamId", sid, "contents", all)));
    }

    // 获取单个AI内容（管理端兼容路径）
    @GetMapping("/api/admin/ai-content/{id}")
    public ResponseEntity<ApiResponse<AiContent>> getAiContentById(@PathVariable String id) {
        for (var stream : dataStore.getAllStreams()) {
            for (AiContent content : dataStore.getAiContents(stream.getId())) {
                if (id.equals(content.getId())) {
                    return ResponseEntity.ok(ApiResponse.ok(content));
                }
            }
        }
        return ResponseEntity.status(404).body(ApiResponse.notFound("内容不存在"));
    }

    // 创建AI内容（管理端兼容路径）
    @PostMapping("/api/admin/ai-content")
    public ResponseEntity<ApiResponse<AiContent>> createAiContent(@RequestBody Map<String, Object> body) {
        String text = (String) body.get("text");
        String side = (String) body.get("side");
        if (text == null || side == null) {
            return ResponseEntity.badRequest().body(ApiResponse.badRequest("缺少必要参数: text, side"));
        }
        AiContent content = AiContent.builder()
                .streamId("stream-001").text(text).content(text).speaker(side)
                .position("left".equals(side) ? "left" : "right").build();
        AiContent created = dataStore.addAiContent("stream-001", content);
        wsHandler.broadcast("newAIContent", Map.of("content", created, "timestamp", Instant.now().toString()));
        return ResponseEntity.ok(ApiResponse.ok("创建成功", created));
    }

    // 更新AI内容（管理端兼容路径）
    @PutMapping("/api/admin/ai-content/{id}")
    public ResponseEntity<ApiResponse<AiContent>> updateAiContent(
            @PathVariable String id, @RequestBody Map<String, Object> body) {
        for (var stream : dataStore.getAllStreams()) {
            for (AiContent content : dataStore.getAiContents(stream.getId())) {
                if (id.equals(content.getId())) {
                    if (body.containsKey("text")) {
                        content.setText((String) body.get("text"));
                        content.setContent((String) body.get("text"));
                    }
                    if (body.containsKey("side")) content.setPosition((String) body.get("side"));
                    return ResponseEntity.ok(ApiResponse.ok("更新成功", content));
                }
            }
        }
        return ResponseEntity.status(404).body(ApiResponse.notFound("内容不存在"));
    }

    // 删除AI内容（管理端兼容路径 - 非v1）
    @DeleteMapping("/api/admin/ai-content/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteAiContent(@PathVariable String id) {
        return deleteContent(id);
    }

    // AI内容列表（管理端兼容路径 - 非v1）
    @GetMapping("/api/admin/ai-content/list")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAdminAiContentListCompat(
            @RequestParam(value = "stream_id", required = false) String streamId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        return getAdminAiContentList(streamId, page, limit);
    }

    // 获取AI内容评论列表（管理端兼容路径 - 非v1）
    @GetMapping("/api/admin/ai-content/{contentId}/comments")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAiContentCommentsCompat(
            @PathVariable String contentId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        return getAiContentComments(contentId, page, pageSize);
    }

    // 删除AI内容评论（管理端兼容路径 - 非v1）
    @DeleteMapping("/api/admin/ai-content/{contentId}/comments/{commentId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteAiContentCommentCompat(
            @PathVariable String contentId,
            @PathVariable String commentId,
            @RequestBody(required = false) Map<String, Object> body) {
        return deleteAiContentComment(contentId, commentId, body);
    }

    // 获取AI内容的评论列表（管理端）
    @GetMapping("/api/v1/admin/ai-content/{contentId}/comments")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAiContentComments(
            @PathVariable String contentId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        for (var stream : dataStore.getAllStreams()) {
            for (AiContent content : dataStore.getAiContents(stream.getId())) {
                if (contentId.equals(content.getId())) {
                    List<AiContent.Comment> all = content.getComments() != null ? content.getComments() : List.of();
                    int total = all.size();
                    int start = (page - 1) * pageSize;
                    int end = Math.min(start + pageSize, total);
                    List<AiContent.Comment> paged = start < total ? all.subList(start, end) : List.of();
                    return ResponseEntity.ok(ApiResponse.ok(Map.of(
                            "contentId", contentId,
                            "contentText", content.getText() != null ? content.getText() : "",
                            "total", total,
                            "page", page,
                            "pageSize", pageSize,
                            "comments", paged)));
                }
            }
        }
        return ResponseEntity.status(404).body(ApiResponse.notFound("Content not found: " + contentId));
    }

    // 删除AI内容的评论（管理端）
    @DeleteMapping("/api/v1/admin/ai-content/{contentId}/comments/{commentId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteAiContentComment(
            @PathVariable String contentId,
            @PathVariable String commentId,
            @RequestBody(required = false) Map<String, Object> body) {
        for (var stream : dataStore.getAllStreams()) {
            for (AiContent content : dataStore.getAiContents(stream.getId())) {
                if (contentId.equals(content.getId())) {
                    List<AiContent.Comment> comments = content.getComments();
                    if (comments == null) {
                        return ResponseEntity.status(404).body(ApiResponse.notFound("Comment not found: " + commentId));
                    }
                    boolean removed = comments.removeIf(c -> commentId.equals(c.getId()));
                    if (removed) {
                        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                                "contentId", contentId,
                                "commentId", commentId,
                                "deleted", true)));
                    }
                    return ResponseEntity.status(404).body(ApiResponse.notFound("Comment not found: " + commentId));
                }
            }
        }
        return ResponseEntity.status(404).body(ApiResponse.notFound("Content not found: " + contentId));
    }

    // AI控制 - 启动 (兼容路径)
    @PostMapping("/api/admin/ai/start")
    public ResponseEntity<ApiResponse<Map<String, Object>>> startAiCompat(@RequestBody Map<String, Object> body) {
        return startAi(body);
    }

    // AI控制 - 启动
    @PostMapping("/api/v1/admin/ai/start")
    public ResponseEntity<ApiResponse<Map<String, Object>>> startAi(@RequestBody Map<String, Object> body) {
        String streamId = (String) body.get("streamId");
        wsHandler.broadcast("aiStatus", Map.of("streamId", streamId, "status", "running"));
        return ResponseEntity.ok(ApiResponse.ok(Map.of("status", "running", "streamId", streamId)));
    }

    // AI控制 - 停止 (兼容路径)
    @PostMapping("/api/admin/ai/stop")
    public ResponseEntity<ApiResponse<Map<String, Object>>> stopAiCompat(@RequestBody Map<String, Object> body) {
        return stopAi(body);
    }

    // AI控制 - 停止
    @PostMapping("/api/v1/admin/ai/stop")
    public ResponseEntity<ApiResponse<Map<String, Object>>> stopAi(@RequestBody Map<String, Object> body) {
        String streamId = (String) body.get("streamId");
        wsHandler.broadcast("aiStatus", Map.of("streamId", streamId, "status", "stopped"));
        return ResponseEntity.ok(ApiResponse.ok(Map.of("status", "stopped", "streamId", streamId)));
    }

    // AI控制 - 切换 (兼容路径)
    @PostMapping("/api/admin/ai/toggle")
    public ResponseEntity<ApiResponse<Map<String, Object>>> toggleAiCompat(@RequestBody Map<String, Object> body) {
        return toggleAi(body);
    }

    // AI控制 - 切换
    @PostMapping("/api/v1/admin/ai/toggle")
    public ResponseEntity<ApiResponse<Map<String, Object>>> toggleAi(@RequestBody Map<String, Object> body) {
        String streamId = (String) body.get("streamId");
        wsHandler.broadcast("aiStatus", Map.of("streamId", streamId, "status", "toggled"));
        return ResponseEntity.ok(ApiResponse.ok(Map.of("status", "toggled", "streamId", streamId)));
    }
}
